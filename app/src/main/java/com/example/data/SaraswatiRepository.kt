package com.example.data

import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class SaraswatiRepository(
    val api: SupabaseApi,
    private val cacheDao: CacheDao,
    val sessionStore: SessionStore,
) {
    private fun isNetworkOffline(e: Throwable): Boolean =
        e is UnknownHostException || e is ConnectException || e is SocketTimeoutException ||
            (e is IOException && e !is SupabaseException)

    private suspend fun fetchAndMirror(
        tableKey: String,
        table: String,
        query: String,
        useAnonOnly: Boolean = false,
    ): Pair<JSONArray, Boolean> {
        return try {
            val arr = api.selectArray(table, query, useAnonOnly)
            cacheDao.putTable(CachedTableEntity(tableKey, arr.toString(), System.currentTimeMillis()))
            arr to true
        } catch (e: Exception) {
            val cached = cacheDao.getTable(tableKey)
            if (cached != null) {
                JSONArray(cached.payloadJson) to false
            } else {
                if (e is SupabaseException && !SupabaseConfig.isConfigured) {
                    JSONArray() to false
                } else if (isNetworkOffline(e)) {
                    JSONArray() to false
                } else {
                    throw e
                }
            }
        }
    }

    // =========================================================================
    // AUTH & PROFILES
    // =========================================================================
    suspend fun signIn(email: String, password: String): RoleProfile {
        val auth = api.signInWithPassword(email, password)
        sessionStore.saveAuthSession(
            accessToken = auth.accessToken,
            refreshToken = auth.refreshToken,
            userId = auth.userId,
            userEmail = auth.email,
            profile = null,
        )
        val profile = loadOrBuildRoleProfile(auth)
        sessionStore.saveAuthSession(
            accessToken = auth.accessToken,
            refreshToken = auth.refreshToken,
            userId = auth.userId,
            userEmail = auth.email,
            profile = profile,
        )
        return profile
    }

    private suspend fun loadOrBuildRoleProfile(auth: AuthResponse): RoleProfile {
        val rows = runCatching {
            api.selectArray("profiles", "select=*&id=eq.${SupabaseApi.encodeParam(auth.userId)}&limit=1")
        }.getOrElse { JSONArray() }

        val obj = rows.optJSONObject(0)
        val rawRole = obj?.optString("role")
        val dept = obj?.optString("department_or_class").orEmpty()
        val role = UserRole.fromRaw(rawRole, dept, auth.metadataRole)
        val name = obj?.optString("full_name")?.takeIf { it.isNotBlank() } ?: auth.fullName
        val initials = obj?.optString("avatar_initials")?.takeIf { it.isNotBlank() }
            ?: name.split(" ").filter { it.isNotBlank() }.take(2)
                .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "VS" }

        val assignedClass = obj?.optString("assigned_class")?.takeIf { it.isNotBlank() && it != "null" }
        val designation = obj?.optString("designation")?.takeIf { it.isNotBlank() && it != "null" }
            ?: when (role) {
                UserRole.PRINCIPAL -> "Principal (प्रधानाचार्य)"
                UserRole.DESIGNER -> "Website Designer & CMS Studio"
                UserRole.TEACHER -> if (assignedClass != null) "Class Teacher · $assignedClass" else "Subject Acharya / Faculty"
                UserRole.STUDENT -> "Student / Parent Portal"
            }

        return RoleProfile(
            id = auth.userId,
            role = role,
            label = role.label,
            shortLabel = role.shortLabel,
            userName = name,
            designation = designation,
            email = obj?.optString("email")?.takeIf { it.isNotBlank() } ?: auth.email,
            departmentOrClass = dept.ifBlank { if (role == UserRole.STUDENT) "Student Portal" else "Academic Faculty" },
            assignedClass = assignedClass,
            initials = initials,
        )
    }

    suspend fun signOut() {
        val auth = sessionStore.currentAuth()
        api.signOut(auth.accessToken)
        sessionStore.clearAuthSession()
        cacheDao.clearPortalCache()
    }

    // =========================================================================
    // PUBLIC WEBSITE: GALLERY, PUBLIC NOTICES, ADMISSION INQUIRY, TC VERIFY
    // =========================================================================
    suspend fun fetchEventGalleryPublic(): Pair<List<EventGalleryRecord>, Boolean> {
        val (arr, isLive) = fetchAndMirror(
            tableKey = "event_gallery",
            table = "event_gallery",
            query = "select=*&order=event_date.desc",
            useAnonOnly = true,
        )
        return parseGallery(arr) to isLive
    }

    suspend fun fetchPublicNotices(): List<NoticeItem> {
        val (arr, _) = fetchAndMirror(
            tableKey = "public_notices",
            table = "notices",
            query = "select=*&order=created_at.desc&limit=8",
            useAnonOnly = true,
        )
        return parseNotices(arr)
    }

    suspend fun fetchSiteCrestLogo(): String? {
        return runCatching {
            val (arr, _) = fetchAndMirror(
                tableKey = "site_cms_crest",
                table = "site_cms_overrides",
                query = "select=override_key,override_value&override_key=eq.site.crest_logo&limit=1",
                useAnonOnly = true,
            )
            val raw = arr.optJSONObject(0)?.optString("override_value")?.trim().orEmpty()
            if (raw.startsWith("https://", true) || raw.startsWith("http://", true) || raw.startsWith("data:image/", true)) {
                raw
            } else null
        }.getOrNull()
    }

    suspend fun submitAdmissionInquiry(
        studentName: String,
        parentName: String,
        phone: String,
        applyingClass: String,
        previousSchool: String,
    ): AdmissionInquiryRecord {
        val payload = JSONObject().apply {
            put("student_name", studentName.trim())
            put("parent_name", parentName.trim())
            put("phone", phone.trim())
            put("applying_class", applyingClass.trim())
            put("previous_school", previousSchool.trim())
            put("status", "New")
        }
        val obj = api.insertRow("admission_inquiries", payload, useAnonOnly = true)
        // Fire notification to Principal (best effort)
        runCatching {
            createNotification(
                targetRole = "Principal",
                title = "New Admission Inquiry: ${studentName.trim()}",
                message = "Parent ${parentName.trim()} (${phone.trim()}) applied for ${applyingClass.trim()}",
                category = "admission",
                actionTab = "inquiries",
            )
        }
        return parseInquiries(JSONArray().put(obj)).first()
    }

    suspend fun verifyPublicTc(lookupNo: String): PublicTcVerificationResult {
        val cleaned = lookupNo.trim()
        val arr = api.callRpcArray(
            fnName = "verify_public_tc",
            params = JSONObject().put("p_lookup_no", cleaned),
            useAnonOnly = true,
        )
        val obj = arr.optJSONObject(0)
        return if (obj == null) {
            PublicTcVerificationResult(
                found = false,
                lookupNumber = cleaned,
                note = "No student record matched \"$cleaned\" in school directory.",
            )
        } else {
            PublicTcVerificationResult(
                found = true,
                lookupNumber = cleaned,
                studentName = obj.optString("student_name"),
                className = obj.optString("class_name"),
                admissionNo = obj.optString("admission_no"),
                rollNo = obj.optString("roll_no"),
                sessionLabel = obj.optString("session_label").ifBlank { "Session 2026-27" },
                tcStatus = obj.optString("tc_status"),
            )
        }
    }

    // =========================================================================
    // PORTAL DATA FETCHERS (REAL SUPABASE + ROOM CACHE MIRROR)
    // =========================================================================
    suspend fun fetchProfiles(): List<UserProfileRecord> {
        val (arr, _) = fetchAndMirror("profiles", "profiles", "select=*&order=created_at.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val dept = o.optString("department_or_class")
            val role = UserRole.fromRaw(o.optString("role"), dept)
            UserProfileRecord(
                id = o.optString("id"),
                fullName = o.optString("full_name"),
                email = o.optString("email"),
                role = role,
                departmentOrClass = dept,
                assignedClass = o.optString("assigned_class").takeIf { it.isNotBlank() && it != "null" },
                phone = o.optString("phone").takeIf { it.isNotBlank() && it != "null" },
                designation = o.optString("designation").takeIf { it.isNotBlank() && it != "null" },
                qualification = o.optString("qualification").takeIf { it.isNotBlank() && it != "null" },
                subjectSpecialty = o.optString("subject_specialty").takeIf { it.isNotBlank() && it != "null" },
                avatarInitials = o.optString("avatar_initials").ifBlank { "VS" },
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchStudents(): List<StudentRecord> {
        val (arr, _) = fetchAndMirror(
            "students",
            "students",
            "select=*&deleted_at=is.null&order=class_name.asc,roll_no.asc",
        )
        return parseStudents(arr)
    }

    suspend fun fetchAttendance(): List<AttendanceRecord> {
        val (arr, _) = fetchAndMirror("attendance", "attendance", "select=*&order=attendance_date.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            AttendanceRecord(
                id = o.optString("id"),
                studentId = o.optString("student_id"),
                attendanceDate = o.optString("attendance_date"),
                className = o.optString("class_name"),
                section = o.optString("section"),
                status = o.optString("status"),
            )
        }
    }

    suspend fun fetchHomework(): List<HomeworkItem> {
        val (arr, _) = fetchAndMirror("homework", "homework", "select=*&order=created_at.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val attArr = o.optJSONArray("attachments") ?: JSONArray()
            val attachments = (0 until attArr.length()).mapNotNull { aIdx ->
                val a = attArr.optJSONObject(aIdx) ?: return@mapNotNull null
                HomeworkAttachment(
                    name = a.optString("name"),
                    type = a.optString("type", "PDF"),
                    size = a.optString("size", ""),
                    storagePath = a.optString("storagePath").takeIf { it.isNotBlank() },
                )
            }
            HomeworkItem(
                id = o.optString("id"),
                title = o.optString("title"),
                description = o.optString("description"),
                className = o.optString("class_name"),
                section = o.optString("section"),
                subject = o.optString("subject"),
                teacherName = o.optString("teacher_name"),
                assignedDate = o.optString("assigned_date"),
                dueDate = o.optString("due_date"),
                status = o.optString("status", "Active"),
                submittedCount = o.optInt("submitted_count", 0),
                totalStudents = o.optInt("total_students", 40),
                attachments = attachments,
            )
        }
    }

    suspend fun fetchNotices(): List<NoticeItem> {
        val (arr, _) = fetchAndMirror("notices", "notices", "select=*&order=created_at.desc")
        return parseNotices(arr)
    }

    suspend fun fetchMarksForTerm(examTerm: String): List<MarksEntryRow> {
        val key = "exam_marks_$examTerm"
        val (arr, _) = fetchAndMirror(
            key,
            "exam_marks",
            "select=*&exam_term=eq.${SupabaseApi.encodeParam(examTerm)}",
        )
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            MarksEntryRow(
                studentId = o.optString("student_id"),
                rollNo = o.optString("roll_no"),
                studentName = o.optString("student_name"),
                className = o.optString("class_name"),
                section = o.optString("section"),
                subject = o.optString("subject"),
                examTerm = o.optString("exam_term"),
                theoryMarks = o.optDouble("theory_marks", 0.0),
                practicalMarks = o.optDouble("practical_marks", 0.0),
                maxTheory = o.optInt("max_theory", 80),
                maxPractical = o.optInt("max_practical", 20),
                remarks = o.optString("remarks"),
            )
        }
    }

    suspend fun fetchInquiries(): List<AdmissionInquiryRecord> {
        val (arr, _) = fetchAndMirror("admission_inquiries", "admission_inquiries", "select=*&order=created_at.desc")
        return parseInquiries(arr)
    }

    suspend fun fetchSyllabusTopics(): List<SyllabusTopicRecord> {
        val (arr, _) = fetchAndMirror("syllabus_topics", "syllabus_topics", "select=*&order=class_name.asc,chapter_no.asc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            SyllabusTopicRecord(
                id = o.optString("id"),
                className = o.optString("class_name"),
                subject = o.optString("subject"),
                chapterNo = o.optInt("chapter_no", 1),
                chapterTitle = o.optString("chapter_title"),
                targetDate = o.optString("target_date"),
                status = o.optString("status", "Pending"),
                createdAt = o.optString("created_at"),
                updatedAt = o.optString("updated_at"),
            )
        }
    }

    suspend fun fetchTimetableSlots(): List<TimetableSlotRecord> {
        val (arr, _) = fetchAndMirror("timetables", "timetables", "select=*&order=period_number.asc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            TimetableSlotRecord(
                id = o.optString("id"),
                className = o.optString("class_name"),
                dayOfWeek = o.optString("day_of_week"),
                periodNumber = o.optInt("period_number", 1),
                startTime = o.optString("start_time"),
                endTime = o.optString("end_time"),
                subject = o.optString("subject"),
                teacherName = o.optString("teacher_name"),
                teacherEmail = o.optString("teacher_email"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchProxyAssignments(): List<ProxyAssignmentRecord> {
        val (arr, _) = fetchAndMirror("proxy_assignments", "proxy_assignments", "select=*&order=proxy_date.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            ProxyAssignmentRecord(
                id = o.optString("id"),
                proxyDate = o.optString("proxy_date"),
                className = o.optString("class_name"),
                periodNumber = o.optInt("period_number", 1),
                subject = o.optString("subject"),
                absentTeacherName = o.optString("absent_teacher_name"),
                substituteTeacherName = o.optString("substitute_teacher_name"),
                status = o.optString("status", "Assigned"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchEvents(): List<SchoolEventRecord> {
        val (arr, _) = fetchAndMirror("events", "events", "select=*&order=date.asc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            SchoolEventRecord(
                id = o.optString("id"),
                title = o.optString("title"),
                date = o.optString("date"),
                category = o.optString("category"),
                description = o.optString("description"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchFeeRecords(): List<FeeRecord> {
        val (arr, _) = fetchAndMirror("fee_records", "fee_records", "select=*&order=created_at.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            FeeRecord(
                id = o.optString("id"),
                studentRollNo = o.optString("student_roll_no"),
                studentName = o.optString("student_name"),
                className = o.optString("class_name"),
                feeMonth = o.optString("fee_month"),
                totalAmount = o.optInt("total_amount", 0),
                paidAmount = o.optInt("paid_amount", 0),
                dueAmount = o.optInt("due_amount", 0),
                paymentMode = o.optString("payment_mode", "Cash"),
                receiptNo = o.optString("receipt_no"),
                status = o.optString("status", "Paid"),
                paymentDate = o.optString("payment_date"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchClassFeeStructures(sessionYear: String): List<ClassFeeStructure> {
        val (arr, _) = fetchAndMirror(
            "class_fee_structures_$sessionYear",
            "class_fee_structures",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}",
        )
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            ClassFeeStructure(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                monthlyTuition = o.optInt("monthly_tuition", 0),
                examFee = o.optInt("exam_fee", 0),
                annualCharges = o.optInt("annual_charges", 0),
            )
        }
    }

    suspend fun fetchStudentFeeAccounts(sessionYear: String): List<StudentFeeAccount> {
        val (arr, _) = fetchAndMirror(
            "student_fee_accounts_$sessionYear",
            "student_fee_accounts",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}",
        )
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            StudentFeeAccount(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                studentId = o.optString("student_id"),
                studentName = o.optString("student_name"),
                rollNo = o.optString("roll_no"),
                className = o.optString("class_name"),
                totalAnnualFee = o.optInt("total_annual_fee", 0),
                discountAmount = o.optInt("discount_amount", 0),
                totalPaid = o.optInt("total_paid", 0),
                pendingDue = o.optInt("pending_due", 0),
                transportOpted = o.optBoolean("transport_opted", false),
                transportMonthlyFee = o.optInt("transport_monthly_fee", 0),
            )
        }
    }

    suspend fun fetchFeeTransactions(sessionYear: String): List<FeeTransaction> {
        val (arr, _) = fetchAndMirror(
            "fee_transactions_$sessionYear",
            "fee_transactions",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&order=created_at.desc",
        )
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            FeeTransaction(
                id = o.optString("id"),
                receiptNo = o.optString("receipt_no"),
                sessionYear = o.optString("session_year"),
                studentId = o.optString("student_id"),
                studentName = o.optString("student_name"),
                rollNo = o.optString("roll_no"),
                className = o.optString("class_name"),
                feeMonths = o.optString("fee_months"),
                amountPaid = o.optInt("amount_paid", 0),
                paymentMode = o.optString("payment_mode", "Cash"),
                paymentDate = o.optString("payment_date"),
                remarks = o.optString("remarks"),
                collectedBy = o.optString("collected_by"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchLeaveApplications(): List<LeaveApplicationRecord> {
        val (arr, _) = fetchAndMirror("leave_applications", "leave_applications", "select=*&order=created_at.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            LeaveApplicationRecord(
                id = o.optString("id"),
                applicantName = o.optString("applicant_name"),
                applicantEmail = o.optString("applicant_email"),
                applicantRole = o.optString("applicant_role"),
                className = o.optString("class_name"),
                fromDate = o.optString("from_date"),
                toDate = o.optString("to_date"),
                reason = o.optString("reason"),
                status = o.optString("status", "Pending"),
                reviewedBy = o.optString("reviewed_by").takeIf { it.isNotBlank() && it != "null" },
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchTransportRoutes(): List<TransportRouteRecord> {
        val (arr, _) = fetchAndMirror("transport_routes", "transport_routes", "select=*&order=route_name.asc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val stopsArr = o.optJSONArray("pickup_stops") ?: JSONArray()
            val stops = (0 until stopsArr.length()).map { sIdx -> stopsArr.optString(sIdx) }.filter { it.isNotBlank() }
            TransportRouteRecord(
                id = o.optString("id"),
                routeName = o.optString("route_name"),
                vehicleNumber = o.optString("vehicle_number"),
                driverName = o.optString("driver_name"),
                driverPhone = o.optString("driver_phone"),
                pickupStops = stops,
                morningTime = o.optString("morning_time"),
                afternoonTime = o.optString("afternoon_time"),
                status = o.optString("status", "Active"),
                createdAt = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchNotifications(): List<NotificationItem> {
        val (arr, _) = fetchAndMirror("notifications", "notifications", "select=*&order=created_at.desc&limit=40")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val targetView = o.optString("action_tab").ifBlank { o.optString("link_tab", "dashboard") }
            NotificationItem(
                id = o.optString("id"),
                targetRole = o.optString("target_role"),
                targetUserEmail = o.optString("target_user_email").takeIf { it.isNotBlank() && it != "null" },
                targetClass = o.optString("target_class").takeIf { it.isNotBlank() && it != "null" },
                title = o.optString("title"),
                detail = o.optString("message"),
                category = o.optString("category", "notice"),
                unread = !o.optBoolean("is_read", false),
                targetView = targetView,
                time = o.optString("created_at"),
            )
        }
    }

    suspend fun fetchAcademicSessions(): List<AcademicSessionRecord> {
        val (arr, _) = fetchAndMirror("academic_sessions", "academic_sessions", "select=*&order=created_at.asc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            AcademicSessionRecord(
                id = o.optString("id"),
                label = o.optString("label"),
                shortLabel = o.optString("short_label"),
                isCurrent = o.optBoolean("is_current", false),
                isArchived = o.optBoolean("is_archived", false),
            )
        }
    }

    suspend fun fetchSavedPapers(): List<SavedPaperRecord> {
        val (arr, _) = fetchAndMirror("question_papers", "question_papers", "select=*&order=created_at.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val payload = o.optJSONObject("paper_payload") ?: JSONObject()
            val secArr = payload.optJSONArray("sections") ?: JSONArray()
            val sections = (0 until secArr.length()).mapNotNull { sIdx ->
                val s = secArr.optJSONObject(sIdx) ?: return@mapNotNull null
                val qArr = s.optJSONArray("questions") ?: JSONArray()
                val questions = (0 until qArr.length()).mapNotNull { qIdx ->
                    val q = qArr.optJSONObject(qIdx) ?: return@mapNotNull null
                    val optsArr = q.optJSONArray("optionsEn") ?: JSONArray()
                    val optsHiArr = q.optJSONArray("optionsHi") ?: JSONArray()
                    PaperQuestion(
                        number = q.optInt("number", qIdx + 1),
                        questionType = q.optString("questionType", "Short Answer"),
                        textEn = q.optString("textEn"),
                        textHi = q.optString("textHi").takeIf { it.isNotBlank() && it != "null" },
                        optionsEn = (0 until optsArr.length()).map { optsArr.optString(it) },
                        optionsHi = (0 until optsHiArr.length()).map { optsHiArr.optString(it) },
                        answerKey = q.optString("answerKey").takeIf { it.isNotBlank() && it != "null" },
                        marks = q.optInt("marks", 1),
                        bloomTag = q.optString("bloomTag", "Understanding"),
                    )
                }
                PaperSection(
                    title = s.optString("title"),
                    instructionEn = s.optString("instructionEn"),
                    instructionHi = s.optString("instructionHi").takeIf { it.isNotBlank() && it != "null" },
                    questions = questions,
                )
            }
            val genInstArr = payload.optJSONArray("generalInstructionsEn") ?: JSONArray()
            val paper = GeneratedQuestionPaper(
                id = payload.optString("id").ifBlank { o.optString("paper_code") },
                schoolName = payload.optString("schoolName").ifBlank { SchoolConstants.SCHOOL_NAME },
                affiliationNo = payload.optString("affiliationNo").ifBlank { SchoolConstants.AFFILIATION },
                session = payload.optString("session").ifBlank { o.optString("session_label") },
                examTitle = o.optString("exam_title"),
                className = o.optString("class_name"),
                subject = o.optString("subject"),
                totalMarks = o.optInt("total_marks", 20),
                durationLabel = payload.optString("durationLabel").ifBlank { "${o.optInt("duration_minutes", 45)} mins" },
                difficulty = o.optString("difficulty"),
                bilingual = o.optBoolean("bilingual", true),
                medium = payload.optString("medium").ifBlank { if (o.optBoolean("bilingual", true)) "Bilingual" else "English" },
                generatedByEngine = payload.optString("generatedByEngine").ifBlank { "SARASWATI Paper Studio" },
                generalInstructionsEn = (0 until genInstArr.length()).map { genInstArr.optString(it) },
                sections = sections,
                generatedAt = o.optString("created_at"),
            )
            SavedPaperRecord(
                id = o.optString("id"),
                paperCode = o.optString("paper_code"),
                className = o.optString("class_name"),
                subject = o.optString("subject"),
                totalMarks = o.optInt("total_marks", 20),
                examTitle = o.optString("exam_title"),
                difficulty = o.optString("difficulty"),
                bilingual = o.optBoolean("bilingual", true),
                prompt = o.optString("prompt"),
                createdAt = o.optString("created_at"),
                paper = paper,
            )
        }
    }

    suspend fun fetchExamPublishSettings(sessionYear: String): List<ExamPublishSettingRecord> {
        val (arr, _) = fetchAndMirror(
            "exam_publish_settings_$sessionYear",
            "exam_publish_settings",
            "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}",
        )
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            ExamPublishSettingRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                examTerm = o.optString("exam_term"),
                workflowStage = o.optString("workflow_stage", "1_SUBJECT_ENTRY"),
                resultStatus = o.optString("result_status", "Draft"),
                publishAt = o.optString("publish_at").takeIf { it.isNotBlank() && it != "null" },
                isLocked = o.optBoolean("is_locked", false),
                principalObjectionNote = o.optString("principal_objection_note").takeIf { it.isNotBlank() && it != "null" },
                principalSigUrl = o.optString("principal_sig_url").takeIf { it.isNotBlank() && it != "null" },
                controllerSigUrl = o.optString("controller_sig_url").takeIf { it.isNotBlank() && it != "null" },
                invigilatorSigUrl = o.optString("invigilator_sig_url").takeIf { it.isNotBlank() && it != "null" },
                classTeacherSigUrl = o.optString("class_teacher_sig_url").takeIf { it.isNotBlank() && it != "null" },
                publishedByCt = o.optString("published_by_ct").takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }

    suspend fun fetchTermLedger(sessionYear: String, className: String? = null): List<TermLedgerEntryRecord> {
        val filter = buildString {
            append("select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}")
            if (!className.isNullOrBlank()) {
                append("&class_name=eq.${SupabaseApi.encodeParam(className)}")
            }
        }
        val (arr, _) = fetchAndMirror("student_exam_ledger_${sessionYear}_${className ?: "all"}", "student_exam_ledger", filter)
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            TermLedgerEntryRecord(
                id = o.optString("id"),
                sessionYear = o.optString("session_year"),
                className = o.optString("class_name"),
                section = o.optString("section", "A"),
                examTerm = o.optString("exam_term"),
                studentRollNo = o.optString("student_roll_no"),
                studentName = o.optString("student_name"),
                subjectName = o.optString("subject_name"),
                writtenMarks = o.optDouble("written_marks", 0.0),
                oralMarks = o.optDouble("oral_marks", 0.0),
                practicalMarks = o.optDouble("practical_marks", 0.0),
                graceMarks = o.optDouble("grace_marks", 0.0),
                isSupplementary = o.optBoolean("is_supplementary", false),
                totalMarks = o.optDouble("total_marks", 0.0),
                isAbsent = o.optBoolean("is_absent", false),
                updatedBy = o.optString("updated_by").takeIf { it.isNotBlank() && it != "null" },
                updatedAt = o.optString("updated_at").takeIf { it.isNotBlank() && it != "null" },
            )
        }
    }

    suspend fun fetchExamSeatingPlans(): List<ExamSeatingPlanRecord> {
        val (arr, _) = fetchAndMirror("exam_seating_plans", "exam_seating_plans", "select=*&order=exam_date.desc")
        return (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            val mArr = o.optJSONArray("seating_matrix") ?: JSONArray()
            val pairs = (0 until mArr.length()).mapNotNull { pIdx ->
                val p = mArr.optJSONObject(pIdx) ?: return@mapNotNull null
                val l = p.optJSONObject("leftStudent") ?: JSONObject()
                val r = p.optJSONObject("rightStudent") ?: JSONObject()
                SeatingPair(
                    benchNo = p.optInt("benchNo", pIdx + 1),
                    leftName = l.optString("name"),
                    leftRoll = l.optString("rollNo"),
                    leftClass = l.optString("className"),
                    rightName = r.optString("name"),
                    rightRoll = r.optString("rollNo"),
                    rightClass = r.optString("className"),
                )
            }
            ExamSeatingPlanRecord(
                id = o.optString("id"),
                examName = o.optString("exam_name"),
                examDate = o.optString("exam_date"),
                roomNumber = o.optString("room_number"),
                classA = o.optString("class_a"),
                classB = o.optString("class_b"),
                seatingMatrix = pairs,
                createdAt = o.optString("created_at"),
            )
        }
    }

    // =========================================================================
    // MUTATIONS (WITH OFFLINE QUEUE FALLBACK)
    // =========================================================================
    suspend fun pendingOfflineCount(): Int = cacheDao.pendingCount()

    suspend fun flushPendingMutations(): Int {
        val list = cacheDao.getPendingMutations()
        var flushed = 0
        for (item in list) {
            try {
                when (item.method) {
                    "INSERT" -> api.insertRow(item.tableName, JSONObject(item.bodyJson))
                    "UPSERT" -> {
                        val raw = item.bodyJson.trim()
                        if (raw.startsWith("[")) {
                            api.upsertRows(item.tableName, JSONArray(raw), item.onConflict)
                        } else {
                            api.upsertRow(item.tableName, JSONObject(raw), item.onConflict)
                        }
                    }
                    "PATCH" -> api.patchRows(item.tableName, item.filterQuery, JSONObject(item.bodyJson))
                    "DELETE" -> api.deleteRows(item.tableName, item.filterQuery)
                }
                cacheDao.deleteMutation(item.id)
                flushed++
            } catch (e: Exception) {
                if (isNetworkOffline(e)) break
                // Drop permanently invalid offline mutations only if rejected by server constraint
                if (e is SupabaseException && e.code in 400..499 && e.code != 401) {
                    cacheDao.deleteMutation(item.id)
                } else break
            }
        }
        return flushed
    }

    private suspend fun executeWithOfflineQueue(
        tableName: String,
        method: String,
        bodyJson: String,
        filterQuery: String = "",
        onConflict: String = "",
        block: suspend () -> Unit,
    ): Boolean {
        return try {
            block()
            true
        } catch (e: Exception) {
            if (isNetworkOffline(e)) {
                cacheDao.enqueueMutation(
                    PendingMutationEntity(
                        tableName = tableName,
                        method = method,
                        filterQuery = filterQuery,
                        onConflict = onConflict,
                        bodyJson = bodyJson,
                        createdAtMs = System.currentTimeMillis(),
                    )
                )
                false
            } else {
                throw e
            }
        }
    }

    suspend fun saveAttendanceBatch(
        rows: List<AttendanceRecord>,
        dateStr: String,
        className: String,
        section: String,
    ): Boolean {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("student_id", r.studentId)
                put("attendance_date", dateStr)
                put("class_name", className)
                put("section", section)
                put("status", r.status)
            })
        }
        return executeWithOfflineQueue(
            tableName = "attendance",
            method = "UPSERT",
            bodyJson = arr.toString(),
            onConflict = "student_id,attendance_date",
        ) {
            api.upsertRows("attendance", arr, "student_id,attendance_date")
        }
    }

    suspend fun createHomework(
        title: String,
        description: String,
        className: String,
        section: String,
        subject: String,
        teacherName: String,
        dueDate: String,
        attachments: List<HomeworkAttachment>,
    ): Boolean {
        val today = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
        val attArr = JSONArray()
        attachments.forEach { a ->
            attArr.put(JSONObject().apply {
                put("name", a.name)
                put("type", a.type)
                put("size", a.size)
                if (!a.storagePath.isNullOrBlank()) put("storagePath", a.storagePath)
            })
        }
        val body = JSONObject().apply {
            put("title", title.trim())
            put("description", description.trim())
            put("class_name", className)
            put("section", section)
            put("subject", subject)
            put("teacher_name", teacherName)
            put("assigned_date", today)
            put("due_date", dueDate.trim())
            put("status", "Active")
            put("submitted_count", 0)
            put("total_students", 40)
            put("attachments", attArr)
        }
        val synced = executeWithOfflineQueue("homework", "INSERT", body.toString()) {
            api.insertRow("homework", body)
        }
        if (synced) {
            runCatching {
                createNotification(
                    targetRole = "Student",
                    targetClass = className,
                    title = "New Homework: $subject",
                    message = "${title.trim()} · Due $dueDate",
                    category = "homework",
                    actionTab = "homework",
                )
            }
        }
        return synced
    }

    suspend fun deleteHomework(id: String) {
        api.deleteRows("homework", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun uploadHomeworkAttachment(
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
    ): HomeworkAttachment {
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val path = "homework/${System.currentTimeMillis()}_$safeName"
        val storedPath = api.uploadStorageBytes(path, bytes, mimeType)
        val sizeKb = "${(bytes.size / 1024).coerceAtLeast(1)} KB"
        val type = if (mimeType.contains("pdf", ignoreCase = true)) "PDF" else "Image"
        return HomeworkAttachment(name = fileName, type = type, size = sizeKb, storagePath = storedPath)
    }

    suspend fun getSignedAttachmentUrl(storagePath: String): String = api.createSignedUrl(storagePath)

    suspend fun createNotice(
        title: String,
        audience: String,
        priority: String,
        issuedBy: String,
    ): Boolean {
        val today = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
        val body = JSONObject().apply {
            put("title", title.trim())
            put("audience", audience)
            put("notice_date", today)
            put("priority", priority)
            put("issued_by", issuedBy)
        }
        return executeWithOfflineQueue("notices", "INSERT", body.toString()) {
            api.insertRow("notices", body)
        }
    }

    suspend fun deleteNotice(id: String) {
        api.deleteRows("notices", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun createStudent(
        admissionNo: String,
        rollNo: String,
        name: String,
        className: String,
        section: String,
        guardianName: String,
        mobile: String,
        fatherName: String,
        house: String,
        address: String,
        academicSession: String,
        email: String = "",
        generatedPassword: String = "",
    ) {
        val body = JSONObject().apply {
            put("admission_no", admissionNo.ifBlank { "SSVM-${System.currentTimeMillis() % 100000}" })
            put("roll_no", rollNo.trim())
            put("name", name.trim())
            put("class_name", className)
            put("section", section)
            put("guardian_name", guardianName.trim())
            put("mobile", mobile.trim())
            put("father_name", fatherName.ifBlank { guardianName.trim() })
            put("house", house)
            put("address", address.trim())
            put("academic_session", academicSession)
            put("fee_status", "Pending")
            put("fee_pending_amount", 0)
            put("status", "Active")
            if (email.isNotBlank()) put("email", email)
            if (generatedPassword.isNotBlank()) put("generated_password", generatedPassword)
            put("auth_provision_status", if (email.isNotBlank()) "Pending" else "Ready")
        }
        api.insertRow("students", body)
    }

    suspend fun updateStudent(id: String, updates: JSONObject) {
        api.patchRows("students", "id=eq.${SupabaseApi.encodeParam(id)}", updates)
    }

    suspend fun issueTcForStudent(id: String) {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        api.patchRows(
            "students",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().apply {
                put("status", "TC_Issued")
                put("tc_issued_at", nowIso)
                put("deleted_at", nowIso)
            },
        )
    }

    suspend fun upsertExamMarks(rows: List<MarksEntryRow>, subject: String, examTerm: String): Boolean {
        val arr = JSONArray()
        rows.forEach { r ->
            arr.put(JSONObject().apply {
                put("student_id", r.studentId)
                put("roll_no", r.rollNo)
                put("student_name", r.studentName)
                put("class_name", r.className)
                put("section", r.section)
                put("subject", subject)
                put("exam_term", examTerm)
                put("theory_marks", r.theoryMarks)
                put("practical_marks", r.practicalMarks)
                put("max_theory", r.maxTheory)
                put("max_practical", r.maxPractical)
                put("remarks", r.remarks)
            })
        }
        return executeWithOfflineQueue(
            tableName = "exam_marks",
            method = "UPSERT",
            bodyJson = arr.toString(),
            onConflict = "student_id,subject,exam_term",
        ) {
            api.upsertRows("exam_marks", arr, "student_id,subject,exam_term")
        }
    }

    suspend fun saveSyllabusTopic(
        className: String,
        subject: String,
        chapterNo: Int,
        chapterTitle: String,
        targetDate: String,
    ) {
        val body = JSONObject().apply {
            put("class_name", className)
            put("subject", subject)
            put("chapter_no", chapterNo)
            put("chapter_title", chapterTitle.trim())
            put("target_date", targetDate)
            put("status", "Pending")
        }
        api.insertRow("syllabus_topics", body)
    }

    suspend fun updateSyllabusStatus(id: String, nextStatus: String) {
        api.patchRows(
            "syllabus_topics",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().put("status", nextStatus),
        )
    }

    suspend fun deleteSyllabusTopic(id: String) {
        api.deleteRows("syllabus_topics", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun createTimetableSlot(
        className: String,
        dayOfWeek: String,
        periodNumber: Int,
        startTime: String,
        endTime: String,
        subject: String,
        teacherName: String,
    ) {
        api.insertRow(
            "timetables",
            JSONObject().apply {
                put("class_name", className)
                put("day_of_week", dayOfWeek)
                put("period_number", periodNumber)
                put("start_time", startTime)
                put("end_time", endTime)
                put("subject", subject)
                put("teacher_name", teacherName)
            },
        )
    }

    suspend fun createProxyAssignment(
        proxyDate: String,
        className: String,
        periodNumber: Int,
        subject: String,
        absentTeacher: String,
        substituteTeacher: String,
    ) {
        api.insertRow(
            "proxy_assignments",
            JSONObject().apply {
                put("proxy_date", proxyDate)
                put("class_name", className)
                put("period_number", periodNumber)
                put("subject", subject)
                put("absent_teacher_name", absentTeacher)
                put("substitute_teacher_name", substituteTeacher)
                put("status", "Assigned")
            },
        )
    }

    suspend fun updateProxyStatus(id: String, status: String) {
        api.patchRows(
            "proxy_assignments",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().put("status", status),
        )
    }

    suspend fun createEvent(title: String, date: String, category: String, description: String) {
        api.insertRow(
            "events",
            JSONObject().apply {
                put("title", title.trim())
                put("date", date)
                put("category", category)
                put("description", description.trim())
            },
        )
    }

    suspend fun deleteEvent(id: String) {
        api.deleteRows("events", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun collectFeePayment(
        student: StudentRecord,
        sessionYear: String,
        feeMonths: String,
        amountPaid: Int,
        paymentMode: String,
        remarks: String,
        collectedBy: String,
        totalAnnualFee: Int = 18000,
    ): FeeTransaction {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val receiptNo = "SSVM-${SimpleDateFormat("yyyyMM", Locale.US).format(Date())}-${(1000..9999).random()}"
        // Ensure student_fee_accounts row exists
        runCatching {
            val existing = api.selectArray(
                "student_fee_accounts",
                "select=*&session_year=eq.${SupabaseApi.encodeParam(sessionYear)}&student_id=eq.${SupabaseApi.encodeParam(student.id)}&limit=1",
            )
            if (existing.length() == 0) {
                api.insertRow(
                    "student_fee_accounts",
                    JSONObject().apply {
                        put("session_year", sessionYear)
                        put("student_id", student.id)
                        put("student_name", student.name)
                        put("roll_no", student.rollNo)
                        put("class_name", student.className)
                        put("total_annual_fee", totalAnnualFee)
                        put("discount_amount", 0)
                        put("total_paid", 0)
                        put("pending_due", totalAnnualFee)
                    },
                )
            }
        }
        val txObj = api.insertRow(
            "fee_transactions",
            JSONObject().apply {
                put("receipt_no", receiptNo)
                put("session_year", sessionYear)
                put("student_id", student.id)
                put("student_name", student.name)
                put("roll_no", student.rollNo)
                put("class_name", student.className)
                put("fee_months", feeMonths.ifBlank { "Tuition Fee" })
                put("amount_paid", amountPaid)
                put("payment_mode", paymentMode)
                put("payment_date", today)
                put("remarks", remarks)
                put("collected_by", collectedBy)
            },
        )
        // Mirror legacy fee_records for complete dashboard parity
        runCatching {
            api.insertRow(
                "fee_records",
                JSONObject().apply {
                    put("student_roll_no", student.rollNo)
                    put("student_name", student.name)
                    put("class_name", student.className)
                    put("fee_month", feeMonths.ifBlank { "Tuition Fee" })
                    put("total_amount", amountPaid)
                    put("paid_amount", amountPaid)
                    put("due_amount", 0)
                    put("payment_mode", paymentMode)
                    put("receipt_no", receiptNo)
                    put("status", "Paid")
                    put("payment_date", today)
                },
            )
        }
        return FeeTransaction(
            id = txObj.optString("id"),
            receiptNo = txObj.optString("receipt_no").ifBlank { receiptNo },
            sessionYear = sessionYear,
            studentId = student.id,
            studentName = student.name,
            rollNo = student.rollNo,
            className = student.className,
            feeMonths = feeMonths,
            amountPaid = amountPaid,
            paymentMode = paymentMode,
            paymentDate = today,
            remarks = remarks,
            collectedBy = collectedBy,
        )
    }

    suspend fun submitLeaveApplication(
        applicantName: String,
        applicantEmail: String,
        applicantRole: String,
        className: String,
        fromDate: String,
        toDate: String,
        reason: String,
    ) {
        api.insertRow(
            "leave_applications",
            JSONObject().apply {
                put("applicant_name", applicantName)
                put("applicant_email", applicantEmail)
                put("applicant_role", applicantRole)
                put("class_name", className)
                put("from_date", fromDate)
                put("to_date", toDate)
                put("reason", reason.trim())
                put("status", "Pending")
            },
        )
    }

    suspend fun updateLeaveStatus(id: String, status: String, reviewedBy: String) {
        api.patchRows(
            "leave_applications",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().apply {
                put("status", status)
                put("reviewed_by", reviewedBy)
            },
        )
    }

    suspend fun updateInquiryStatus(id: String, status: String) {
        api.patchRows(
            "admission_inquiries",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().put("status", status),
        )
    }

    suspend fun updateTransportStatus(id: String, status: String) {
        api.patchRows(
            "transport_routes",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().put("status", status),
        )
    }

    suspend fun createTransportRoute(
        routeName: String,
        vehicleNumber: String,
        driverName: String,
        driverPhone: String,
        stops: List<String>,
        morningTime: String,
        afternoonTime: String,
    ) {
        api.insertRow(
            "transport_routes",
            JSONObject().apply {
                put("route_name", routeName.trim())
                put("vehicle_number", vehicleNumber.trim())
                put("driver_name", driverName.trim())
                put("driver_phone", driverPhone.trim())
                put("pickup_stops", JSONArray(stops))
                put("morning_time", morningTime)
                put("afternoon_time", afternoonTime)
                put("status", "Active")
            },
        )
    }

    suspend fun uploadGalleryPhoto(
        eventTitle: String,
        category: String,
        eventDate: String,
        description: String,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
    ) {
        val safe = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val path = "gallery/${System.currentTimeMillis()}_$safe"
        api.uploadStorageBytes(path, bytes, mimeType)
        val publicUrl = "${SupabaseConfig.url}/storage/v1/object/public/${SupabaseConfig.bucket}/$path"
        api.insertRow(
            "event_gallery",
            JSONObject().apply {
                put("event_title", eventTitle.trim())
                put("function_name", eventTitle.trim())
                put("event_date", eventDate)
                put("category", category)
                put("image_url", publicUrl)
                put("description", description.trim())
            },
        )
    }

    suspend fun deleteGalleryItem(id: String) {
        api.deleteRows("event_gallery", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun saveQuestionPaper(paper: GeneratedQuestionPaper, prompt: String) {
        val secArr = JSONArray()
        paper.sections.forEach { sec ->
            val qArr = JSONArray()
            sec.questions.forEach { q ->
                qArr.put(JSONObject().apply {
                    put("number", q.number)
                    put("questionType", q.questionType)
                    put("textEn", q.textEn)
                    if (q.textHi != null) put("textHi", q.textHi)
                    put("optionsEn", JSONArray(q.optionsEn))
                    put("optionsHi", JSONArray(q.optionsHi))
                    if (q.answerKey != null) put("answerKey", q.answerKey)
                    put("marks", q.marks)
                    put("bloomTag", q.bloomTag)
                })
            }
            secArr.put(JSONObject().apply {
                put("title", sec.title)
                put("instructionEn", sec.instructionEn)
                if (sec.instructionHi != null) put("instructionHi", sec.instructionHi)
                put("questions", qArr)
            })
        }
        val payload = JSONObject().apply {
            put("id", paper.id)
            put("schoolName", paper.schoolName)
            put("affiliationNo", paper.affiliationNo)
            put("session", paper.session)
            put("examTitle", paper.examTitle)
            put("className", paper.className)
            put("subject", paper.subject)
            put("totalMarks", paper.totalMarks)
            put("durationLabel", paper.durationLabel)
            put("difficulty", paper.difficulty)
            put("bilingual", paper.bilingual)
            put("medium", paper.medium)
            put("generatedByEngine", paper.generatedByEngine)
            put("generalInstructionsEn", JSONArray(paper.generalInstructionsEn))
            put("sections", secArr)
        }
        api.insertRow(
            "question_papers",
            JSONObject().apply {
                put("paper_code", paper.id)
                put("session_label", paper.session)
                put("exam_title", paper.examTitle)
                put("class_name", paper.className)
                put("subject", paper.subject)
                put("total_marks", paper.totalMarks)
                put("duration_minutes", 45)
                put("difficulty", paper.difficulty)
                put("bilingual", paper.bilingual)
                put("prompt", prompt)
                put("paper_payload", payload)
            },
        )
    }

    suspend fun deleteQuestionPaper(id: String) {
        api.deleteRows("question_papers", "id=eq.${SupabaseApi.encodeParam(id)}")
    }

    suspend fun createUserAccount(
        fullName: String,
        email: String,
        password: String,
        role: UserRole,
        departmentOrClass: String,
    ): Boolean {
        val (_, requiresConfirmation) = api.signUpSecondaryUser(
            email = email,
            password = password,
            fullName = fullName,
            roleWire = if (role == UserRole.DESIGNER) "teacher" else role.wireValue,
            departmentOrClass = if (role == UserRole.DESIGNER) "Designer / Web Master" else departmentOrClass,
        )
        return requiresConfirmation
    }

    suspend fun assignClassTeacher(profileId: String, className: String?) {
        api.patchRows(
            "profiles",
            "id=eq.${SupabaseApi.encodeParam(profileId)}",
            JSONObject().put("assigned_class", className ?: JSONObject.NULL),
        )
    }

    suspend fun markNotificationRead(id: String) {
        api.patchRows(
            "notifications",
            "id=eq.${SupabaseApi.encodeParam(id)}",
            JSONObject().put("is_read", true),
        )
    }

    suspend fun createNotification(
        targetRole: String,
        title: String,
        message: String,
        category: String,
        actionTab: String,
        targetClass: String? = null,
        targetUserEmail: String? = null,
    ) {
        val body = JSONObject().apply {
            put("target_role", targetRole)
            put("title", title)
            put("message", message)
            put("category", category)
            put("action_tab", actionTab)
            if (!targetClass.isNullOrBlank()) put("target_class", targetClass)
            if (!targetUserEmail.isNullOrBlank()) put("target_user_email", targetUserEmail)
        }
        try {
            api.insertRow("notifications", body, useAnonOnly = true)
        } catch (_: Exception) {
            // Fallback for older schema column link_tab & lowercase target_role
            val alt = JSONObject(body.toString()).apply {
                remove("action_tab")
                put("link_tab", actionTab)
                put("target_role", targetRole.lowercase())
            }
            runCatching { api.insertRow("notifications", alt, useAnonOnly = true) }
        }
    }

    // =========================================================================
    // JSON PARSING HELPERS
    // =========================================================================
    private fun parseStudents(arr: JSONArray): List<StudentRecord> =
        (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            StudentRecord(
                id = o.optString("id"),
                admissionNo = o.optString("admission_no"),
                rollNo = o.optString("roll_no"),
                name = o.optString("name"),
                className = o.optString("class_name"),
                section = o.optString("section"),
                guardianName = o.optString("guardian_name"),
                mobile = o.optString("mobile"),
                attendancePct = o.optDouble("attendance_pct", 100.0),
                feeStatus = o.optString("fee_status", "Pending"),
                feePendingAmount = o.optInt("fee_pending_amount", 0),
                house = o.optString("house", "Nalanda"),
                bloodGroup = o.optString("blood_group", "O+"),
                address = o.optString("address"),
                lastExamPct = o.optDouble("last_exam_pct", 0.0),
                userId = o.optString("user_id").takeIf { it.isNotBlank() && it != "null" },
                deletedAt = o.optString("deleted_at").takeIf { it.isNotBlank() && it != "null" },
                photoUrl = o.optString("photo_url").takeIf { it.isNotBlank() && it != "null" },
                fatherName = o.optString("father_name"),
                penId = o.optString("pen_id"),
                apaarId = o.optString("apaar_id"),
                academicSession = o.optString("academic_session").ifBlank { "Session 2026-27" },
                status = o.optString("status").ifBlank { "Active" },
                tcIssuedAt = o.optString("tc_issued_at").takeIf { it.isNotBlank() && it != "null" },
                email = o.optString("email"),
                generatedPassword = o.optString("generated_password"),
                authProvisionStatus = o.optString("auth_provision_status").ifBlank { "Ready" },
            )
        }

    private fun parseNotices(arr: JSONArray): List<NoticeItem> =
        (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            NoticeItem(
                id = o.optString("id"),
                title = o.optString("title"),
                audience = o.optString("audience"),
                date = o.optString("notice_date").ifBlank { o.optString("created_at").take(10) },
                priority = o.optString("priority", "General"),
                issuedBy = o.optString("issued_by"),
            )
        }

    private fun parseInquiries(arr: JSONArray): List<AdmissionInquiryRecord> =
        (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            AdmissionInquiryRecord(
                id = o.optString("id"),
                studentName = o.optString("student_name"),
                parentName = o.optString("parent_name"),
                phone = o.optString("phone"),
                applyingClass = o.optString("applying_class"),
                previousSchool = o.optString("previous_school"),
                status = o.optString("status", "New"),
                createdAt = o.optString("created_at"),
                updatedAt = o.optString("updated_at"),
            )
        }

    private fun parseGallery(arr: JSONArray): List<EventGalleryRecord> =
        (0 until arr.length()).mapNotNull { idx ->
            val o = arr.optJSONObject(idx) ?: return@mapNotNull null
            EventGalleryRecord(
                id = o.optString("id"),
                eventTitle = o.optString("event_title"),
                functionName = o.optString("function_name"),
                eventDate = o.optString("event_date"),
                category = o.optString("category"),
                imageUrl = o.optString("image_url"),
                description = o.optString("description"),
                createdAt = o.optString("created_at"),
            )
        }
}
