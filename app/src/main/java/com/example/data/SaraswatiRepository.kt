/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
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

    private fun isOfflineOrKeyFallback(e: Throwable): Boolean =
        SupabaseConfig.isBackendKeyIssue(e) || isNetworkOffline(e)

    private suspend fun fetchAndMirror(
        tableKey: String,
        table: String,
        query: String,
        useAnonOnly: Boolean = false,
    ): Pair<JSONArray, Boolean> {
        if (!SupabaseConfig.isConfigured) {
            val cached = cacheDao.getTable(tableKey)
            return if (cached != null) JSONArray(cached.payloadJson) to false else JSONArray() to false
        }
        return try {
            val arr = api.selectArray(table, query, useAnonOnly)
            cacheDao.putTable(CachedTableEntity(tableKey, arr.toString(), System.currentTimeMillis()))
            arr to true
        } catch (e: Exception) {
            val cached = cacheDao.getTable(tableKey)
            if (cached != null) {
                JSONArray(cached.payloadJson) to false
            } else if (isOfflineOrKeyFallback(e)) {
                JSONArray() to false
            } else {
                throw e
            }
        }
    }

    // =========================================================================
    // AUTH & PROFILES
    // =========================================================================
    suspend fun signIn(email: String, password: String): RoleProfile {
        val auth = try {
            api.signInWithPassword(email, password)
        } catch (e: Exception) {
            if (com.example.utils.AppReviewAuth.matchesReviewCredentials(email, password)) {
                val reviewProfile = com.example.utils.AppReviewAuth.buildReviewerProfile()
                sessionStore.saveAuthSession(
                    accessToken = com.example.utils.AppReviewAuth.REVIEW_SANDBOX_MARKER,
                    refreshToken = "",
                    userId = reviewProfile.id,
                    userEmail = reviewProfile.email,
                    profile = reviewProfile,
                )
                return reviewProfile
            }
            throw e
        }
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
        if (auth.accessToken.isNotBlank() && auth.accessToken != com.example.utils.AppReviewAuth.REVIEW_SANDBOX_MARKER) {
            api.signOut(auth.accessToken)
        }
        sessionStore.clearAuthSession()
        cacheDao.clearPortalCache()
    }

    // =========================================================================
    // PUBLIC WEBSITE: GALLERY, PUBLIC NOTICES, ADMISSION INQUIRY, TC VERIFY
    // =========================================================================
    suspend fun readCachedEventGallery(): List<EventGalleryRecord> {
        val cached = cacheDao.getTable("event_gallery") ?: return emptyList()
        return runCatching { parseGallery(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedPublicNotices(): List<NoticeItem> {
        val cached = cacheDao.getTable("public_notices") ?: return emptyList()
        return runCatching { parseNotices(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedCrestLogo(): String? {
        val cached = cacheDao.getTable("site_cms_crest") ?: return null
        val raw = runCatching { JSONArray(cached.payloadJson).optJSONObject(0)?.optString("override_value")?.trim() }.getOrNull().orEmpty()
        return raw.takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) || it.startsWith("data:image/", true) }
    }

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
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        val payload = JSONObject().apply {
            put("student_name", studentName.trim())
            put("parent_name", parentName.trim())
            put("phone", phone.trim())
            put("applying_class", applyingClass.trim())
            put("previous_school", previousSchool.trim())
            put("status", "New")
        }
        if (SupabaseConfig.isConfigured) {
            try {
                val obj = api.insertRow("admission_inquiries", payload, useAnonOnly = true)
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
            } catch (e: Exception) {
                if (!isOfflineOrKeyFallback(e)) throw e
            }
        }

        // Seamless local fallback: save in Room & queue for live cloud sync once key/network is ready
        val localId = "loc-inq-${System.currentTimeMillis()}"
        val localObj = JSONObject(payload.toString()).apply {
            put("id", localId)
            put("created_at", nowIso)
            put("updated_at", nowIso)
        }
        val existingArr = cacheDao.getTable("local_admission_inquiries")
            ?.let { runCatching { JSONArray(it.payloadJson) }.getOrNull() }
            ?: JSONArray()
        val updatedArr = JSONArray().apply {
            put(localObj)
            for (i in 0 until existingArr.length()) put(existingArr.get(i))
        }
        cacheDao.putTable(CachedTableEntity("local_admission_inquiries", updatedArr.toString(), System.currentTimeMillis()))
        cacheDao.enqueueMutation(
            PendingMutationEntity(
                tableName = "admission_inquiries",
                method = "INSERT",
                filterQuery = "",
                onConflict = "",
                bodyJson = payload.toString(),
                createdAtMs = System.currentTimeMillis(),
            )
        )
        return parseInquiries(JSONArray().put(localObj)).first()
    }

    suspend fun verifyPublicTc(lookupNo: String): PublicTcVerificationResult {
        val cleaned = lookupNo.trim()
        if (SupabaseConfig.isConfigured) {
            try {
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
            } catch (e: Exception) {
                if (!isOfflineOrKeyFallback(e)) throw e
            }
        }

        // Seamless local / demo directory verification fallback
        val cachedStudents = readCachedStudents()
        val pool = if (cachedStudents.isNotEmpty()) cachedStudents else com.example.utils.AppReviewAuth.sampleStudents()
        val matched = pool.firstOrNull {
            it.admissionNo.equals(cleaned, ignoreCase = true) ||
                it.rollNo.equals(cleaned, ignoreCase = true)
        }
        return if (matched != null) {
            PublicTcVerificationResult(
                found = true,
                lookupNumber = cleaned,
                studentName = matched.name,
                className = "${matched.className}-${matched.section}",
                admissionNo = matched.admissionNo,
                rollNo = matched.rollNo,
                sessionLabel = matched.academicSession,
                tcStatus = if (matched.status == "TC_Issued") "TC Issued (Verified)" else "Active Enrolled Student",
                note = if (SupabaseConfig.isConfigured) "Verified from offline directory cache" else "Verified from offline school directory",
            )
        } else {
            PublicTcVerificationResult(
                found = false,
                lookupNumber = cleaned,
                note = "No match found in local directory for \"$cleaned\" (Demo IDs: SSVM-2601, SSVM-2602). Live sync activates once SUPABASE_ANON_KEY is set.",
            )
        }
    }

    // =========================================================================
    // INSTANT PORTAL CACHE PRELOADERS (ROOM)
    // =========================================================================
    suspend fun readCachedStudents(): List<StudentRecord> {
        val cached = cacheDao.getTable("students") ?: return emptyList()
        return runCatching { parseStudents(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedProfiles(): List<UserProfileRecord> {
        val cached = cacheDao.getTable("profiles") ?: return emptyList()
        return runCatching { parseProfiles(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedAttendance(): List<AttendanceRecord> {
        val cached = cacheDao.getTable("attendance") ?: return emptyList()
        return runCatching { parseAttendance(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedHomework(): List<HomeworkItem> {
        val cached = cacheDao.getTable("homework") ?: return emptyList()
        return runCatching { parseHomework(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedNotices(): List<NoticeItem> {
        val cached = cacheDao.getTable("notices") ?: return emptyList()
        return runCatching { parseNotices(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    suspend fun readCachedEvents(): List<SchoolEventRecord> {
        val cached = cacheDao.getTable("events") ?: return emptyList()
        return runCatching { parseEvents(JSONArray(cached.payloadJson)) }.getOrDefault(emptyList())
    }

    // =========================================================================
    // PORTAL DATA FETCHERS (REAL SUPABASE + ROOM CACHE MIRROR)
    // =========================================================================
    suspend fun fetchProfiles(): List<UserProfileRecord> {
        val (arr, _) = fetchAndMirror("profiles", "profiles", "select=*&order=created_at.desc")
        return parseProfiles(arr)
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
        return parseAttendance(arr)
    }

    suspend fun fetchHomework(): List<HomeworkItem> {
        val (arr, _) = fetchAndMirror("homework", "homework", "select=*&order=created_at.desc")
        return parseHomework(arr)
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
        val remote = parseInquiries(arr)
        val localRaw = cacheDao.getTable("local_admission_inquiries")?.payloadJson
        val local = if (!localRaw.isNullOrBlank()) {
            runCatching { parseInquiries(JSONArray(localRaw)) }.getOrDefault(emptyList())
        } else emptyList()
        return (local + remote).distinctBy { "${it.studentName}_${it.phone}_${it.applyingClass}" }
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
        return parseEvents(arr)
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

    suspend fun getQueuedOperations(): List<com.example.enterprise.QueuedOperationRecord> =
        cacheDao.getPendingMutations().map { com.example.enterprise.OfflineSyncEngine.unwrapEntity(it) }

    suspend fun flushPendingMutations(): Int = flushOfflineQueueWithConflictCheck().syncedCount

    suspend fun flushOfflineQueueWithConflictCheck(): com.example.enterprise.OfflineFlushSummary {
        val entities = cacheDao.getPendingMutations()
        var flushed = 0
        val conflicts = mutableListOf<com.example.enterprise.SyncConflictRecord>()

        for (entity in entities) {
            val op = com.example.enterprise.OfflineSyncEngine.unwrapEntity(entity)
            try {
                // Conflict check when remote table row might have been edited more recently
                if (op.tableName in com.example.enterprise.OfflineSyncEngine.MONITORED_TABLES && op.filterQuery.isNotBlank()) {
                    val remoteObj = runCatching {
                        api.selectArray(op.tableName, "select=*&${op.filterQuery}&limit=1").optJSONObject(0)
                    }.getOrNull()
                    if (remoteObj != null) {
                        val remoteUpdatedAt = remoteObj.optString("updated_at")
                            .ifBlank { remoteObj.optString("created_at") }
                        if (com.example.enterprise.OfflineSyncEngine.hasNewerRemoteConflict(
                                clientUpdatedAtIso = op.clientUpdatedAtIso,
                                baseRemoteUpdatedAtIso = op.baseRemoteUpdatedAtIso,
                                remoteUpdatedAtIso = remoteUpdatedAt,
                                localPayloadJson = op.payloadJson,
                                remotePayloadJson = remoteObj.toString(),
                            )
                        ) {
                            conflicts += com.example.enterprise.SyncConflictRecord(
                                operationId = op.operationId,
                                localEntityId = entity.id,
                                tableName = op.tableName,
                                method = op.method,
                                filterQuery = op.filterQuery,
                                onConflict = op.onConflict,
                                recordKey = op.recordKey,
                                summaryLabel = op.summaryLabel,
                                clientUpdatedAtIso = op.clientUpdatedAtIso,
                                remoteUpdatedAtIso = remoteUpdatedAt,
                                localPayloadJson = op.payloadJson,
                                remotePayloadJson = remoteObj.toString(),
                                diffRows = com.example.enterprise.OfflineSyncEngine.computeFieldDiff(
                                    op.payloadJson,
                                    remoteObj.toString(),
                                ),
                            )
                            continue
                        }
                    }
                }

                replayRawOperation(op.tableName, op.method, op.filterQuery, op.onConflict, op.payloadJson)
                cacheDao.deleteMutation(entity.id)
                flushed++
            } catch (e: Exception) {
                if (isNetworkOffline(e)) break
                if (e is SupabaseException && e.code in 400..499 && e.code != 401) {
                    cacheDao.deleteMutation(entity.id)
                } else break
            }
        }
        return com.example.enterprise.OfflineFlushSummary(
            syncedCount = flushed,
            conflictsDetected = conflicts,
            remainingCount = cacheDao.pendingCount(),
        )
    }

    suspend fun resolveOfflineConflict(
        conflict: com.example.enterprise.SyncConflictRecord,
        choice: com.example.enterprise.ConflictResolutionChoice,
    ): Boolean {
        if (choice == com.example.enterprise.ConflictResolutionChoice.KEEP_LOCAL) {
            replayRawOperation(
                tableName = conflict.tableName,
                method = conflict.method,
                filterQuery = conflict.filterQuery,
                onConflict = conflict.onConflict,
                payloadJson = conflict.localPayloadJson,
            )
        }
        cacheDao.deleteMutation(conflict.localEntityId)
        return true
    }

    private suspend fun replayRawOperation(
        tableName: String,
        method: String,
        filterQuery: String,
        onConflict: String,
        payloadJson: String,
    ) {
        when (method) {
            "INSERT" -> api.insertRow(tableName, JSONObject(payloadJson))
            "UPSERT" -> {
                val raw = payloadJson.trim()
                if (raw.startsWith("[")) {
                    api.upsertRows(tableName, JSONArray(raw), onConflict)
                } else {
                    api.upsertRow(tableName, JSONObject(raw), onConflict)
                }
            }
            "PATCH" -> api.patchRows(tableName, filterQuery, JSONObject(payloadJson))
            "DELETE" -> api.deleteRows(tableName, filterQuery)
        }
    }

    suspend fun executeWithOfflineQueue(
        tableName: String,
        method: String,
        bodyJson: String,
        filterQuery: String = "",
        onConflict: String = "",
        recordKey: String = onConflict,
        summaryLabel: String = "$tableName ($method)",
        baseRemoteUpdatedAtIso: String? = null,
        block: suspend () -> Unit,
    ): Boolean {
        return try {
            block()
            true
        } catch (e: Exception) {
            if (isOfflineOrKeyFallback(e)) {
                val nowMs = System.currentTimeMillis()
                val opId = com.example.enterprise.OfflineSyncEngine.newOperationId()
                val clientIso = com.example.enterprise.OfflineSyncEngine.formatIsoTimestamp(nowMs)
                val envelope = com.example.enterprise.OfflineSyncEngine.buildEnvelopeJson(
                    operationId = opId,
                    tableName = tableName,
                    method = method,
                    recordKey = recordKey,
                    summaryLabel = summaryLabel,
                    payloadJson = bodyJson,
                    clientUpdatedAtIso = clientIso,
                    baseRemoteUpdatedAtIso = baseRemoteUpdatedAtIso,
                )
                cacheDao.enqueueMutation(
                    PendingMutationEntity(
                        tableName = tableName,
                        method = method,
                        filterQuery = filterQuery,
                        onConflict = onConflict,
                        bodyJson = envelope,
                        createdAtMs = nowMs,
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
            filterQuery = "attendance_date=eq.${SupabaseApi.encodeParam(dateStr)}&class_name=eq.${SupabaseApi.encodeParam(className)}",
            onConflict = "student_id,attendance_date",
            recordKey = "$className-$section ($dateStr)",
            summaryLabel = "Attendance $className-$section ($dateStr · ${rows.size} students)",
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
        val txPayload = JSONObject().apply {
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
        }
        var txObj: JSONObject = txPayload
        val synced = executeWithOfflineQueue(
            tableName = "fee_transactions",
            method = "INSERT",
            bodyJson = txPayload.toString(),
            filterQuery = "receipt_no=eq.${SupabaseApi.encodeParam(receiptNo)}",
            recordKey = receiptNo,
            summaryLabel = "Fee Receipt $receiptNo (${student.name} · ₹$amountPaid)",
        ) {
            txObj = api.insertRow("fee_transactions", txPayload)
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
        }
        return FeeTransaction(
            id = txObj.optString("id").ifBlank { "offline-tx-${System.currentTimeMillis()}" },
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
            remarks = if (synced) remarks else "${remarks.ifBlank { "" }} [Queued Offline]".trim(),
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
    private fun parseProfiles(arr: JSONArray): List<UserProfileRecord> =
        (0 until arr.length()).mapNotNull { idx ->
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

    private fun parseAttendance(arr: JSONArray): List<AttendanceRecord> =
        (0 until arr.length()).mapNotNull { idx ->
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

    private fun parseHomework(arr: JSONArray): List<HomeworkItem> =
        (0 until arr.length()).mapNotNull { idx ->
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

    private fun parseEvents(arr: JSONArray): List<SchoolEventRecord> =
        (0 until arr.length()).mapNotNull { idx ->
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

    // =========================================================================
    // IMPORTANT DOWNLOADS (PUBLIC + PORTAL · SUPABASE + LOCAL ROOM FALLBACK)
    // =========================================================================
    suspend fun readCachedImportantDownloads(): List<ImportantDownloadRecord> {
        val raw = cacheDao.getTable("important_downloads_v1")?.payloadJson
        val parsed = if (!raw.isNullOrBlank()) {
            com.example.utils.ImportantDownloadsEngine.parseList(raw)
        } else emptyList()
        return if (parsed.isNotEmpty()) parsed else com.example.utils.ImportantDownloadsEngine.STARTER_DOWNLOADS
    }

    suspend fun fetchImportantDownloads(): List<ImportantDownloadRecord> {
        val localCached = readCachedImportantDownloads()
        val deletedIds = cacheDao.getTable("important_downloads_deleted_v1")
            ?.payloadJson
            ?.let { runCatching { JSONArray(it) }.getOrNull() }
            ?.let { arr -> (0 until arr.length()).map { arr.optString(it) }.toSet() }
            ?: emptySet()

        if (!SupabaseConfig.isConfigured) {
            return localCached.filterNot { it.id in deletedIds }
        }

        val remoteList: List<ImportantDownloadRecord> = runCatching {
            val arr = api.selectArray("important_downloads", "select=*&order=created_at.desc", useAnonOnly = true)
            com.example.utils.ImportantDownloadsEngine.parseList(arr.toString())
        }.getOrElse {
            runCatching {
                val arr = api.selectArray(
                    "site_cms_overrides",
                    "select=override_value&override_key=eq.site.important_downloads_v1&limit=1",
                    useAnonOnly = true,
                )
                val json = arr.optJSONObject(0)?.optString("override_value").orEmpty()
                if (json.isNotBlank()) com.example.utils.ImportantDownloadsEngine.parseList(json) else emptyList()
            }.getOrDefault(emptyList())
        }

        val localCustomOrCached = localCached.filter { !it.isSynced || it.localFilePath != null }
        val merged = (remoteList + localCustomOrCached)
            .distinctBy { it.id }
            .filterNot { it.id in deletedIds }
            .ifEmpty {
                com.example.utils.ImportantDownloadsEngine.STARTER_DOWNLOADS.filterNot { it.id in deletedIds }
            }
        cacheDao.putTable(
            CachedTableEntity(
                "important_downloads_v1",
                com.example.utils.ImportantDownloadsEngine.serializeList(merged),
                System.currentTimeMillis(),
            )
        )
        return merged
    }

    suspend fun publishImportantDownload(
        actor: RoleProfile,
        title: String,
        category: String,
        description: String,
        targetClass: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        localFilePath: String,
    ): Pair<List<ImportantDownloadRecord>, Boolean> {
        require(com.example.utils.ImportantDownloadsEngine.canManageDownloads(actor.role)) {
            "Only Principal (Admin) or Designer can publish Important Downloads."
        }
        val safeName = com.example.utils.ImportantDownloadsEngine.sanitizeFileName(fileName)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val recordId = "dl-${System.currentTimeMillis()}-${(100..999).random()}"
        val formatLabel = com.example.utils.ImportantDownloadsEngine.resolveFormatLabel(safeName, mimeType)

        var storagePath: String? = null
        var publicUrl: String? = null
        var syncedRemote = false

        if (SupabaseConfig.isConfigured) {
            runCatching {
                val remotePath = "important-downloads/${System.currentTimeMillis()}_$safeName"
                storagePath = api.uploadStorageBytes(remotePath, bytes, mimeType)
                publicUrl = "${SupabaseConfig.url}/storage/v1/object/public/${SupabaseConfig.bucket}/$remotePath"
                val row = JSONObject().apply {
                    put("id", recordId)
                    put("title", title.trim())
                    put("category", category)
                    put("description", description.trim())
                    put("file_name", safeName)
                    put("mime_type", mimeType)
                    put("file_ext_label", formatLabel)
                    put("file_size_bytes", bytes.size.toLong())
                    put("storage_path", storagePath)
                    put("public_url", publicUrl)
                    put("target_class", targetClass.trim().ifBlank { "All Classes" })
                    put("uploaded_by", actor.userName)
                    put("uploaded_role", actor.role.wireValue)
                    put("created_at", today)
                }
                val tableOk = runCatching { api.insertRow("important_downloads", row) }.isSuccess
                syncedRemote = tableOk
            }
        }

        val newRecord = ImportantDownloadRecord(
            id = recordId,
            title = title.trim(),
            category = category,
            description = description.trim(),
            fileName = safeName,
            mimeType = mimeType,
            fileExtLabel = formatLabel,
            fileSizeBytes = bytes.size.toLong(),
            storagePath = storagePath,
            publicUrl = publicUrl,
            localFilePath = localFilePath,
            targetClass = targetClass.trim().ifBlank { "All Classes" },
            uploadedBy = actor.userName,
            uploadedRole = actor.role.wireValue,
            createdAt = today,
            isSynced = syncedRemote,
        )

        val current = fetchImportantDownloads()
        val updated = listOf(newRecord) + current.filterNot { it.id == newRecord.id }

        if (SupabaseConfig.isConfigured && !syncedRemote) {
            syncedRemote = runCatching {
                api.upsertRow(
                    "site_cms_overrides",
                    JSONObject().apply {
                        put("override_key", "site.important_downloads_v1")
                        put("override_value", com.example.utils.ImportantDownloadsEngine.serializeList(updated))
                        put("override_type", "meta")
                        put("updated_by", actor.userName)
                    },
                    "override_key",
                )
                true
            }.getOrDefault(false)
        }

        val finalList = if (syncedRemote && !newRecord.isSynced) {
            updated.map { if (it.id == newRecord.id) it.copy(isSynced = true) else it }
        } else updated

        cacheDao.putTable(
            CachedTableEntity(
                "important_downloads_v1",
                com.example.utils.ImportantDownloadsEngine.serializeList(finalList),
                System.currentTimeMillis(),
            )
        )
        return finalList to syncedRemote
    }

    suspend fun deleteImportantDownload(
        actor: RoleProfile,
        record: ImportantDownloadRecord,
    ): List<ImportantDownloadRecord> {
        require(com.example.utils.ImportantDownloadsEngine.canManageDownloads(actor.role)) {
            "Only Principal (Admin) or Designer can delete Important Downloads."
        }
        if (SupabaseConfig.isConfigured) {
            runCatching { api.deleteRows("important_downloads", "id=eq.${SupabaseApi.encodeParam(record.id)}") }
            record.storagePath?.let { path -> runCatching { api.deleteStorageObject(path) } }
        }

        val deletedSet = (cacheDao.getTable("important_downloads_deleted_v1")
            ?.payloadJson
            ?.let { runCatching { JSONArray(it) }.getOrNull() }
            ?.let { arr -> (0 until arr.length()).map { arr.optString(it) } }
            ?: emptyList()).toMutableSet()
        deletedSet.add(record.id)
        cacheDao.putTable(
            CachedTableEntity(
                "important_downloads_deleted_v1",
                JSONArray(deletedSet.toList()).toString(),
                System.currentTimeMillis(),
            )
        )

        val current = readCachedImportantDownloads()
        val next = current.filterNot { it.id == record.id }
        cacheDao.putTable(
            CachedTableEntity(
                "important_downloads_v1",
                com.example.utils.ImportantDownloadsEngine.serializeList(next),
                System.currentTimeMillis(),
            )
        )
        if (SupabaseConfig.isConfigured) {
            runCatching {
                api.upsertRow(
                    "site_cms_overrides",
                    JSONObject().apply {
                        put("override_key", "site.important_downloads_v1")
                        put("override_value", com.example.utils.ImportantDownloadsEngine.serializeList(next))
                        put("override_type", "meta")
                        put("updated_by", actor.userName)
                    },
                    "override_key",
                )
            }
        }
        return next
    }

    suspend fun downloadRemoteDocumentBytes(record: ImportantDownloadRecord): ByteArray? {
        if (!SupabaseConfig.isConfigured) return null
        val candidateUrl = record.storagePath?.let { path ->
            runCatching { api.createSignedUrl(path) }.getOrNull()
        } ?: record.publicUrl
        if (candidateUrl.isNullOrBlank()) return null
        return runCatching { api.downloadBytes(candidateUrl) }.getOrNull()
    }

    // =========================================================================
    // TOPPERS & ALUMNI, PTM BOOKING, SMART LIBRARY, CERTIFICATES HUB
    // =========================================================================
    private suspend fun readCmsModuleJson(cacheKey: String, overrideKey: String): String? {
        val local = cacheDao.getTable(cacheKey)?.payloadJson
        if (!SupabaseConfig.isConfigured) return local
        val remote = runCatching {
            val arr = api.selectArray(
                "site_cms_overrides",
                "select=override_value&override_key=eq.${SupabaseApi.encodeParam(overrideKey)}&limit=1",
                useAnonOnly = true,
            )
            arr.optJSONObject(0)?.optString("override_value")?.takeIf { it.isNotBlank() }
        }.getOrNull()
        if (!remote.isNullOrBlank()) {
            cacheDao.putTable(CachedTableEntity(cacheKey, remote, System.currentTimeMillis()))
            return remote
        }
        return local
    }

    private suspend fun writeCmsModuleJson(
        cacheKey: String,
        overrideKey: String,
        json: String,
        actorName: String,
    ): Boolean {
        cacheDao.putTable(CachedTableEntity(cacheKey, json, System.currentTimeMillis()))
        if (!SupabaseConfig.isConfigured) return false
        return runCatching {
            api.upsertRow(
                "site_cms_overrides",
                JSONObject().apply {
                    put("override_key", overrideKey)
                    put("override_value", json)
                    put("override_type", "meta")
                    put("updated_by", actorName)
                },
                "override_key",
            )
            true
        }.getOrDefault(false)
    }

    suspend fun readCachedToppersAlumni(): List<TopperAlumniRecord> =
        cacheDao.getTable("topper_alumni_v1")?.payloadJson
            ?.let { com.example.utils.CampusExtensionsEngine.parseToppers(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_TOPPERS_ALUMNI

    suspend fun fetchToppersAlumni(): List<TopperAlumniRecord> =
        readCmsModuleJson("topper_alumni_v1", "site.topper_alumni_v1")
            ?.let { com.example.utils.CampusExtensionsEngine.parseToppers(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_TOPPERS_ALUMNI

    suspend fun saveToppersAlumni(list: List<TopperAlumniRecord>, actorName: String): Boolean =
        writeCmsModuleJson(
            cacheKey = "topper_alumni_v1",
            overrideKey = "site.topper_alumni_v1",
            json = com.example.utils.CampusExtensionsEngine.serializeToppers(list),
            actorName = actorName,
        )

    suspend fun readCachedPtmSlots(): List<PtmSlotRecord> =
        cacheDao.getTable("ptm_slots_v1")?.payloadJson
            ?.let { com.example.utils.CampusExtensionsEngine.parsePtmSlots(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_PTM_SLOTS

    suspend fun fetchPtmSlots(): List<PtmSlotRecord> =
        readCmsModuleJson("ptm_slots_v1", "site.ptm_slots_v1")
            ?.let { com.example.utils.CampusExtensionsEngine.parsePtmSlots(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_PTM_SLOTS

    suspend fun savePtmSlots(list: List<PtmSlotRecord>, actorName: String): Boolean =
        writeCmsModuleJson(
            cacheKey = "ptm_slots_v1",
            overrideKey = "site.ptm_slots_v1",
            json = com.example.utils.CampusExtensionsEngine.serializePtmSlots(list),
            actorName = actorName,
        )

    suspend fun readCachedLibraryBooks(): List<LibraryBookRecord> =
        cacheDao.getTable("library_books_v1")?.payloadJson
            ?.let { com.example.utils.CampusExtensionsEngine.parseBooks(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_LIBRARY_BOOKS

    suspend fun fetchLibraryBooks(): List<LibraryBookRecord> =
        readCmsModuleJson("library_books_v1", "site.library_books_v1")
            ?.let { com.example.utils.CampusExtensionsEngine.parseBooks(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_LIBRARY_BOOKS

    suspend fun saveLibraryBooks(list: List<LibraryBookRecord>, actorName: String): Boolean =
        writeCmsModuleJson(
            cacheKey = "library_books_v1",
            overrideKey = "site.library_books_v1",
            json = com.example.utils.CampusExtensionsEngine.serializeBooks(list),
            actorName = actorName,
        )

    suspend fun readCachedLibraryLoans(): List<LibraryLoanRecord> =
        cacheDao.getTable("library_loans_v1")?.payloadJson
            ?.let { com.example.utils.CampusExtensionsEngine.parseLoans(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_LIBRARY_LOANS

    suspend fun fetchLibraryLoans(): List<LibraryLoanRecord> =
        readCmsModuleJson("library_loans_v1", "site.library_loans_v1")
            ?.let { com.example.utils.CampusExtensionsEngine.parseLoans(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_LIBRARY_LOANS

    suspend fun saveLibraryLoans(list: List<LibraryLoanRecord>, actorName: String): Boolean =
        writeCmsModuleJson(
            cacheKey = "library_loans_v1",
            overrideKey = "site.library_loans_v1",
            json = com.example.utils.CampusExtensionsEngine.serializeLoans(list),
            actorName = actorName,
        )

    suspend fun readCachedCertificates(): List<CertificateIssueRecord> =
        cacheDao.getTable("certificates_v1")?.payloadJson
            ?.let { com.example.utils.CampusExtensionsEngine.parseCertificates(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_CERTIFICATES

    suspend fun fetchCertificates(): List<CertificateIssueRecord> =
        readCmsModuleJson("certificates_v1", "site.certificates_v1")
            ?.let { com.example.utils.CampusExtensionsEngine.parseCertificates(it) }
            ?.takeIf { it.isNotEmpty() }
            ?: com.example.utils.CampusExtensionsEngine.DEFAULT_CERTIFICATES

    suspend fun saveCertificates(list: List<CertificateIssueRecord>, actorName: String): Boolean =
        writeCmsModuleJson(
            cacheKey = "certificates_v1",
            overrideKey = "site.certificates_v1",
            json = com.example.utils.CampusExtensionsEngine.serializeCertificates(list),
            actorName = actorName,
        )

    // =========================================================================
    // ENTERPRISE CORE ENGINE PERSISTENCE (DOC INTEGRITY, SNAPSHOTS, SOLVER, BULK)
    // =========================================================================
    suspend fun readCachedDocumentVerifications(): List<com.example.enterprise.DocumentVerificationRecord> =
        cacheDao.getTable("document_verifications_v1")?.payloadJson
            ?.let { com.example.enterprise.DocumentIntegrityEngine.parseList(it) }
            .orEmpty()

    suspend fun fetchDocumentVerifications(): List<com.example.enterprise.DocumentVerificationRecord> {
        val remoteTableList = if (SupabaseConfig.isConfigured) {
            runCatching {
                val arr = api.selectArray(
                    "document_verifications",
                    "select=*&order=issued_at.desc&limit=100",
                    useAnonOnly = true,
                )
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val code = o.optString("verification_code").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    com.example.enterprise.DocumentVerificationRecord(
                        verificationCode = code,
                        docType = o.optString("doc_type"),
                        studentName = o.optString("student_name"),
                        rollNo = o.optString("roll_no"),
                        className = o.optString("class_name"),
                        sessionYear = o.optString("session_year"),
                        issuedAtIso = o.optString("issued_at"),
                        sha256Digest = o.optString("sha256_digest"),
                        payloadSnapshotJson = o.optString("payload_snapshot"),
                    )
                }
            }.getOrNull()
        } else null

        val cmsFallback = readCmsModuleJson("document_verifications_v1", "site.document_verifications_v1")
            ?.let { com.example.enterprise.DocumentIntegrityEngine.parseList(it) }
            .orEmpty()

        val merged = ((remoteTableList ?: emptyList()) + cmsFallback + readCachedDocumentVerifications())
            .distinctBy { it.verificationCode }
        if (merged.isNotEmpty()) {
            cacheDao.putTable(
                CachedTableEntity(
                    "document_verifications_v1",
                    com.example.enterprise.DocumentIntegrityEngine.serializeList(merged),
                    System.currentTimeMillis(),
                ),
            )
        }
        return merged
    }

    suspend fun saveDocumentVerification(
        record: com.example.enterprise.DocumentVerificationRecord,
        actorName: String,
    ): Boolean {
        val current = readCachedDocumentVerifications().filterNot { it.verificationCode == record.verificationCode }
        val next = (listOf(record) + current).take(120)
        val serialized = com.example.enterprise.DocumentIntegrityEngine.serializeList(next)
        cacheDao.putTable(CachedTableEntity("document_verifications_v1", serialized, System.currentTimeMillis()))

        if (!SupabaseConfig.isConfigured) return false
        var savedRemotely = runCatching {
            api.upsertRow(
                "document_verifications",
                JSONObject().apply {
                    put("verification_code", record.verificationCode)
                    put("doc_type", record.docType)
                    put("student_name", record.studentName)
                    put("roll_no", record.rollNo)
                    put("class_name", record.className)
                    put("session_year", record.sessionYear)
                    put("issued_at", record.issuedAtIso)
                    put("sha256_digest", record.sha256Digest)
                    put("payload_snapshot", record.payloadSnapshotJson)
                },
                "verification_code",
            )
            true
        }.getOrDefault(false)

        val singleKey = "doc.verify.${record.verificationCode}"
        val singleJson = com.example.enterprise.DocumentIntegrityEngine.serializeList(listOf(record))
        val cmsSingleOk = writeCmsModuleJson(
            cacheKey = "doc_verify_${record.verificationCode}",
            overrideKey = singleKey,
            json = singleJson,
            actorName = actorName,
        )
        val cmsListOk = writeCmsModuleJson(
            cacheKey = "document_verifications_v1",
            overrideKey = "site.document_verifications_v1",
            json = serialized,
            actorName = actorName,
        )
        savedRemotely = savedRemotely || cmsSingleOk || cmsListOk
        return savedRemotely
    }

    suspend fun verifyDocumentByCode(rawCode: String): com.example.enterprise.DocumentVerificationOutcome {
        val code = com.example.enterprise.DocumentIntegrityEngine.extractVerifyCode(rawCode)
            ?: return com.example.enterprise.DocumentIntegrityEngine.verifyRecord(null)

        // 1. Check dedicated document_verifications table if configured
        val fromRemoteTable = if (SupabaseConfig.isConfigured) {
            runCatching {
                val arr = api.selectArray(
                    "document_verifications",
                    "select=*&verification_code=eq.${SupabaseApi.encodeParam(code)}&limit=1",
                    useAnonOnly = true,
                )
                arr.optJSONObject(0)?.let { o ->
                    com.example.enterprise.DocumentVerificationRecord(
                        verificationCode = o.optString("verification_code", code),
                        docType = o.optString("doc_type"),
                        studentName = o.optString("student_name"),
                        rollNo = o.optString("roll_no"),
                        className = o.optString("class_name"),
                        sessionYear = o.optString("session_year"),
                        issuedAtIso = o.optString("issued_at"),
                        sha256Digest = o.optString("sha256_digest"),
                        payloadSnapshotJson = o.optString("payload_snapshot"),
                    )
                }
            }.getOrNull()
        } else null

        // 2. Check CMS override per-code & list fallback
        val fromCmsSingle = readCmsModuleJson("doc_verify_$code", "doc.verify.$code")
            ?.let { com.example.enterprise.DocumentIntegrityEngine.parseList(it).firstOrNull() }

        val fromList = fetchDocumentVerifications().firstOrNull {
            it.verificationCode.equals(code, ignoreCase = true)
        }

        val match = fromRemoteTable ?: fromCmsSingle ?: fromList
        return com.example.enterprise.DocumentIntegrityEngine.verifyRecord(match)
            .let { if (it.verificationCode.isBlank()) it.copy(verificationCode = code) else it }
    }

    suspend fun readCachedStateSnapshots(): List<com.example.enterprise.StateSnapshotRecord> =
        cacheDao.getTable("state_snapshots_v1")?.payloadJson
            ?.let { com.example.enterprise.SnapshotRollbackEngine.parseSnapshots(it) }
            .orEmpty()

    suspend fun fetchStateSnapshots(): List<com.example.enterprise.StateSnapshotRecord> {
        val remoteTable = if (SupabaseConfig.isConfigured) {
            runCatching {
                val arr = api.selectArray(
                    "state_snapshots",
                    "select=*&order=created_at_ms.desc&limit=40",
                    useAnonOnly = false,
                )
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("snapshot_id").ifBlank { o.optString("id") }.takeIf { it.isNotBlank() }
                        ?: return@mapNotNull null
                    com.example.enterprise.StateSnapshotRecord(
                        snapshotId = id,
                        operationType = o.optString("operation_type"),
                        targetTable = o.optString("target_table"),
                        summaryLabel = o.optString("summary_label"),
                        actorName = o.optString("actor_name"),
                        actorEmail = o.optString("actor_email"),
                        actorRole = o.optString("actor_role"),
                        createdAtMs = o.optLong("created_at_ms", 0L),
                        createdAtIso = o.optString("created_at_iso"),
                        affectedCount = o.optInt("affected_count", 0),
                        beforeStateJson = o.optString("before_state"),
                        afterStateJson = o.optString("after_state"),
                        restoredAtIso = o.optString("restored_at_iso").takeIf { it.isNotBlank() && it != "null" },
                    )
                }
            }.getOrNull()
        } else null

        val cmsList = readCmsModuleJson("state_snapshots_v1", "enterprise.state_snapshots_v1")
            ?.let { com.example.enterprise.SnapshotRollbackEngine.parseSnapshots(it) }
            .orEmpty()

        val merged = ((remoteTable ?: emptyList()) + cmsList + readCachedStateSnapshots())
            .distinctBy { it.snapshotId }
            .sortedByDescending { it.createdAtMs }
            .take(com.example.enterprise.SnapshotRollbackEngine.MAX_SNAPSHOT_HISTORY)
        if (merged.isNotEmpty()) {
            cacheDao.putTable(
                CachedTableEntity(
                    "state_snapshots_v1",
                    com.example.enterprise.SnapshotRollbackEngine.serializeSnapshots(merged),
                    System.currentTimeMillis(),
                ),
            )
        }
        return merged
    }

    suspend fun saveStateSnapshot(snapshot: com.example.enterprise.StateSnapshotRecord): List<com.example.enterprise.StateSnapshotRecord> {
        val next = (listOf(snapshot) + readCachedStateSnapshots().filterNot { it.snapshotId == snapshot.snapshotId })
            .take(com.example.enterprise.SnapshotRollbackEngine.MAX_SNAPSHOT_HISTORY)
        val serialized = com.example.enterprise.SnapshotRollbackEngine.serializeSnapshots(next)
        cacheDao.putTable(CachedTableEntity("state_snapshots_v1", serialized, System.currentTimeMillis()))

        if (SupabaseConfig.isConfigured) {
            runCatching {
                api.upsertRow(
                    "state_snapshots",
                    JSONObject().apply {
                        put("snapshot_id", snapshot.snapshotId)
                        put("operation_type", snapshot.operationType)
                        put("target_table", snapshot.targetTable)
                        put("summary_label", snapshot.summaryLabel)
                        put("actor_name", snapshot.actorName)
                        put("actor_email", snapshot.actorEmail)
                        put("actor_role", snapshot.actorRole)
                        put("created_at_ms", snapshot.createdAtMs)
                        put("created_at_iso", snapshot.createdAtIso)
                        put("affected_count", snapshot.affectedCount)
                        put("before_state", snapshot.beforeStateJson)
                        put("after_state", snapshot.afterStateJson)
                        put("restored_at_iso", snapshot.restoredAtIso ?: JSONObject.NULL)
                    },
                    "snapshot_id",
                )
            }
            writeCmsModuleJson("state_snapshots_v1", "enterprise.state_snapshots_v1", serialized, snapshot.actorName)
        }
        return next
    }

    suspend fun replaceTimetableSlots(slots: List<TimetableSlotRecord>): Boolean {
        val arr = JSONArray()
        slots.forEach { s ->
            arr.put(JSONObject().apply {
                put("class_name", s.className)
                put("day_of_week", s.dayOfWeek)
                put("period_number", s.periodNumber)
                put("start_time", s.startTime)
                put("end_time", s.endTime)
                put("subject", s.subject)
                put("teacher_name", s.teacherName)
                if (s.teacherEmail.isNotBlank()) put("teacher_email", s.teacherEmail)
            })
        }
        cacheDao.putTable(CachedTableEntity("timetables", arr.toString(), System.currentTimeMillis()))
        if (!SupabaseConfig.isConfigured) return false
        return runCatching {
            val classes = slots.map { it.className }.distinct()
            classes.forEach { cls ->
                runCatching { api.deleteRows("timetables", "class_name=eq.${SupabaseApi.encodeParam(cls)}") }
            }
            slots.chunked(80).forEach { chunk ->
                val chunkArr = JSONArray()
                chunk.forEach { s ->
                    chunkArr.put(JSONObject().apply {
                        put("class_name", s.className)
                        put("day_of_week", s.dayOfWeek)
                        put("period_number", s.periodNumber)
                        put("start_time", s.startTime)
                        put("end_time", s.endTime)
                        put("subject", s.subject)
                        put("teacher_name", s.teacherName)
                        if (s.teacherEmail.isNotBlank()) put("teacher_email", s.teacherEmail)
                    })
                }
                api.insertRows("timetables", chunkArr)
            }
            true
        }.getOrDefault(false)
    }

    suspend fun promoteStudentsToNextClass(studentIds: List<String>, targetClass: String): Int {
        var count = 0
        studentIds.forEach { id ->
            runCatching {
                api.patchRows(
                    "students",
                    "id=eq.${SupabaseApi.encodeParam(id)}",
                    JSONObject().put("class_name", targetClass),
                )
                count++
            }
        }
        return count
    }

    suspend fun batchSoftArchiveStudents(studentIds: List<String>): Int {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date())
        var count = 0
        studentIds.forEach { id ->
            runCatching {
                api.patchRows(
                    "students",
                    "id=eq.${SupabaseApi.encodeParam(id)}",
                    JSONObject().apply {
                        put("status", "Archived")
                        put("deleted_at", nowIso)
                    },
                )
                count++
            }
        }
        return count
    }
}

