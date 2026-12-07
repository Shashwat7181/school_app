package com.example

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.model.*
import com.example.utils.AcademicLogic
import com.example.utils.AiSahayakEngine
import com.example.utils.EnterpriseErpLogic
import com.example.utils.ExamEngineLogic
import com.example.utils.FestivalThemeEngine
import com.example.utils.NotificationHelper
import com.example.utils.PaperBuilder
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class UiToast(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val message: String = "",
    val isError: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = SaraswatiDatabase.getInstance(application)
    val sessionStore = SessionStore(application)
    private val api = SupabaseApi(sessionStore)
    val repo = SaraswatiRepository(api, db.cacheDao(), sessionStore)
    val erpRepo = SaraswatiErpRepository(api, db.cacheDao(), repo)

    val isDarkMode = sessionStore.isDarkMode.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val hasSeenOnboarding = sessionStore.hasSeenOnboarding.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val biometricEnabled = sessionStore.biometricEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val notificationsEnabled = sessionStore.notificationsEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val activeSession = sessionStore.activeAcademicSession.stateIn(viewModelScope, SharingStarted.Eagerly, "Session 2026-27")

    private val _onboardingInitialized = MutableStateFlow(false)
    val onboardingInitialized: StateFlow<Boolean> = _onboardingInitialized.asStateFlow()

    private val _showOnboarding = MutableStateFlow(false)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()

    private val _currentProfile = MutableStateFlow<RoleProfile?>(null)
    val currentProfile: StateFlow<RoleProfile?> = _currentProfile.asStateFlow()

    private val _biometricLocked = MutableStateFlow(false)
    val biometricLocked: StateFlow<Boolean> = _biometricLocked.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isOffline = MutableStateFlow(false)
    val isOffline: StateFlow<Boolean> = _isOffline.asStateFlow()

    private val _pendingMutationCount = MutableStateFlow(0)
    val pendingMutationCount: StateFlow<Int> = _pendingMutationCount.asStateFlow()

    private val _lastSyncLabel = MutableStateFlow("Not synced yet")
    val lastSyncLabel: StateFlow<String> = _lastSyncLabel.asStateFlow()

    private val _toast = MutableStateFlow<UiToast?>(null)
    val toast: StateFlow<UiToast?> = _toast.asStateFlow()

    // Login State
    private val _loginBusy = MutableStateFlow(false)
    val loginBusy: StateFlow<Boolean> = _loginBusy.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    // Public Website State
    private val _publicGallery = MutableStateFlow<List<EventGalleryRecord>>(emptyList())
    val publicGallery: StateFlow<List<EventGalleryRecord>> = _publicGallery.asStateFlow()

    private val _publicNotices = MutableStateFlow<List<NoticeItem>>(emptyList())
    val publicNotices: StateFlow<List<NoticeItem>> = _publicNotices.asStateFlow()

    private val _crestLogoUrl = MutableStateFlow<String?>(null)
    val crestLogoUrl: StateFlow<String?> = _crestLogoUrl.asStateFlow()

    private val _inquiryBusy = MutableStateFlow(false)
    val inquiryBusy: StateFlow<Boolean> = _inquiryBusy.asStateFlow()

    private val _inquirySuccess = MutableStateFlow<AdmissionInquiryRecord?>(null)
    val inquirySuccess: StateFlow<AdmissionInquiryRecord?> = _inquirySuccess.asStateFlow()

    private val _tcBusy = MutableStateFlow(false)
    val tcBusy: StateFlow<Boolean> = _tcBusy.asStateFlow()

    private val _tcResult = MutableStateFlow<PublicTcVerificationResult?>(null)
    val tcResult: StateFlow<PublicTcVerificationResult?> = _tcResult.asStateFlow()

    private val _cmsOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    val cmsOverrides: StateFlow<Map<String, String>> = _cmsOverrides.asStateFlow()

    private val _activeFestival = MutableStateFlow<FestivalDetectionResult?>(null)
    val activeFestival: StateFlow<FestivalDetectionResult?> = _activeFestival.asStateFlow()

    private val _reportVerifyBusy = MutableStateFlow(false)
    val reportVerifyBusy: StateFlow<Boolean> = _reportVerifyBusy.asStateFlow()

    private val _reportVerifyResult = MutableStateFlow<PublicReportCardVerificationResult?>(null)
    val reportVerifyResult: StateFlow<PublicReportCardVerificationResult?> = _reportVerifyResult.asStateFlow()

    // Portal Live Data (Zero Fake Seed Data)
    private val _profiles = MutableStateFlow<List<UserProfileRecord>>(emptyList())
    val profiles: StateFlow<List<UserProfileRecord>> = _profiles.asStateFlow()

    private val _students = MutableStateFlow<List<StudentRecord>>(emptyList())
    val students: StateFlow<List<StudentRecord>> = _students.asStateFlow()

    private val _attendance = MutableStateFlow<List<AttendanceRecord>>(emptyList())
    val attendance: StateFlow<List<AttendanceRecord>> = _attendance.asStateFlow()

    private val _homework = MutableStateFlow<List<HomeworkItem>>(emptyList())
    val homework: StateFlow<List<HomeworkItem>> = _homework.asStateFlow()

    private val _notices = MutableStateFlow<List<NoticeItem>>(emptyList())
    val notices: StateFlow<List<NoticeItem>> = _notices.asStateFlow()

    private val _marksRows = MutableStateFlow<List<MarksEntryRow>>(emptyList())
    val marksRows: StateFlow<List<MarksEntryRow>> = _marksRows.asStateFlow()

    private val _selectedMarksTerm = MutableStateFlow("Half Yearly")
    val selectedMarksTerm: StateFlow<String> = _selectedMarksTerm.asStateFlow()

    private val _inquiries = MutableStateFlow<List<AdmissionInquiryRecord>>(emptyList())
    val inquiries: StateFlow<List<AdmissionInquiryRecord>> = _inquiries.asStateFlow()

    private val _syllabusTopics = MutableStateFlow<List<SyllabusTopicRecord>>(emptyList())
    val syllabusTopics: StateFlow<List<SyllabusTopicRecord>> = _syllabusTopics.asStateFlow()

    private val _timetables = MutableStateFlow<List<TimetableSlotRecord>>(emptyList())
    val timetables: StateFlow<List<TimetableSlotRecord>> = _timetables.asStateFlow()

    private val _proxies = MutableStateFlow<List<ProxyAssignmentRecord>>(emptyList())
    val proxies: StateFlow<List<ProxyAssignmentRecord>> = _proxies.asStateFlow()

    private val _events = MutableStateFlow<List<SchoolEventRecord>>(emptyList())
    val events: StateFlow<List<SchoolEventRecord>> = _events.asStateFlow()

    private val _feeRecords = MutableStateFlow<List<FeeRecord>>(emptyList())
    val feeRecords: StateFlow<List<FeeRecord>> = _feeRecords.asStateFlow()

    private val _feeStructures = MutableStateFlow<List<ClassFeeStructure>>(emptyList())
    val feeStructures: StateFlow<List<ClassFeeStructure>> = _feeStructures.asStateFlow()

    private val _feeAccounts = MutableStateFlow<List<StudentFeeAccount>>(emptyList())
    val feeAccounts: StateFlow<List<StudentFeeAccount>> = _feeAccounts.asStateFlow()

    private val _feeTransactions = MutableStateFlow<List<FeeTransaction>>(emptyList())
    val feeTransactions: StateFlow<List<FeeTransaction>> = _feeTransactions.asStateFlow()

    private val _leaves = MutableStateFlow<List<LeaveApplicationRecord>>(emptyList())
    val leaves: StateFlow<List<LeaveApplicationRecord>> = _leaves.asStateFlow()

    private val _transportRoutes = MutableStateFlow<List<TransportRouteRecord>>(emptyList())
    val transportRoutes: StateFlow<List<TransportRouteRecord>> = _transportRoutes.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _savedPapers = MutableStateFlow<List<SavedPaperRecord>>(emptyList())
    val savedPapers: StateFlow<List<SavedPaperRecord>> = _savedPapers.asStateFlow()

    private val _academicSessions = MutableStateFlow<List<AcademicSessionRecord>>(emptyList())
    val academicSessions: StateFlow<List<AcademicSessionRecord>> = _academicSessions.asStateFlow()

    private val _seatingPlans = MutableStateFlow<List<ExamSeatingPlanRecord>>(emptyList())
    val seatingPlans: StateFlow<List<ExamSeatingPlanRecord>> = _seatingPlans.asStateFlow()

    private val _publishSettings = MutableStateFlow<List<ExamPublishSettingRecord>>(emptyList())
    val publishSettings: StateFlow<List<ExamPublishSettingRecord>> = _publishSettings.asStateFlow()

    private val _termLedger = MutableStateFlow<List<TermLedgerEntryRecord>>(emptyList())
    val termLedger: StateFlow<List<TermLedgerEntryRecord>> = _termLedger.asStateFlow()

    private val _classExamSchemes = MutableStateFlow<List<ClassExamSchemeRecord>>(emptyList())
    val classExamSchemes: StateFlow<List<ClassExamSchemeRecord>> = _classExamSchemes.asStateFlow()

    private val _studentEvalMeta = MutableStateFlow<List<StudentEvaluationMetaRecord>>(emptyList())
    val studentEvalMeta: StateFlow<List<StudentEvaluationMetaRecord>> = _studentEvalMeta.asStateFlow()

    private val _teacherAssignments = MutableStateFlow<List<TeacherSubjectAssignmentRecord>>(emptyList())
    val teacherAssignments: StateFlow<List<TeacherSubjectAssignmentRecord>> = _teacherAssignments.asStateFlow()

    private val _examAuditLogs = MutableStateFlow<List<ExamAuditLogRecord>>(emptyList())
    val examAuditLogs: StateFlow<List<ExamAuditLogRecord>> = _examAuditLogs.asStateFlow()

    private val _archivedStudents = MutableStateFlow<List<StudentRecord>>(emptyList())
    val archivedStudents: StateFlow<List<StudentRecord>> = _archivedStudents.asStateFlow()

    // Enterprise ERP State
    private val _branches = MutableStateFlow<List<SchoolBranch>>(SaraswatiErpRepository.DEFAULT_BRANCHES)
    val branches: StateFlow<List<SchoolBranch>> = _branches.asStateFlow()

    private val _activeBranchId = MutableStateFlow("branch-hq")
    val activeBranchId: StateFlow<String> = _activeBranchId.asStateFlow()

    private val _salaryProfiles = MutableStateFlow<List<StaffSalaryProfile>>(emptyList())
    val salaryProfiles: StateFlow<List<StaffSalaryProfile>> = _salaryProfiles.asStateFlow()

    private val _payrollLines = MutableStateFlow<List<PayrollLineItem>>(emptyList())
    val payrollLines: StateFlow<List<PayrollLineItem>> = _payrollLines.asStateFlow()

    private val _accountingVouchers = MutableStateFlow<List<AccountingVoucher>>(emptyList())
    val accountingVouchers: StateFlow<List<AccountingVoucher>> = _accountingVouchers.asStateFlow()

    private val _gatewayConfig = MutableStateFlow(PaymentGatewayConfig())
    val gatewayConfig: StateFlow<PaymentGatewayConfig> = _gatewayConfig.asStateFlow()

    private val _gatewayOrders = MutableStateFlow<List<GatewayOrderRecord>>(emptyList())
    val gatewayOrders: StateFlow<List<GatewayOrderRecord>> = _gatewayOrders.asStateFlow()

    private val _biometricDevices = MutableStateFlow<List<BiometricDevice>>(SaraswatiErpRepository.DEFAULT_DEVICES)
    val biometricDevices: StateFlow<List<BiometricDevice>> = _biometricDevices.asStateFlow()

    private val _identityBindings = MutableStateFlow<List<IdentityTokenBinding>>(emptyList())
    val identityBindings: StateFlow<List<IdentityTokenBinding>> = _identityBindings.asStateFlow()

    private val _biometricPunches = MutableStateFlow<List<BiometricPunchEvent>>(emptyList())
    val biometricPunches: StateFlow<List<BiometricPunchEvent>> = _biometricPunches.asStateFlow()

    private val _securityAuditLogs = MutableStateFlow<List<SecurityAuditEntry>>(emptyList())
    val securityAuditLogs: StateFlow<List<SecurityAuditEntry>> = _securityAuditLogs.asStateFlow()

    private val _aiMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                sender = "assistant",
                text = "Namaste! Main SARASWATI AI Sahayak hoon. Attendance, Fees, Homework, Admissions ya TC Verification ke baare me poochhein.",
                timestamp = "Now",
            )
        )
    )
    val aiMessages: StateFlow<List<ChatMessage>> = _aiMessages.asStateFlow()

    private val seenNotificationIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            sessionStore.hasSeenOnboarding.first()
            // Match web app startup: always land directly on PublicSchoolScreen first; tour stays on-demand
            _showOnboarding.value = false
            _onboardingInitialized.value = true

            val auth = sessionStore.currentAuth()
            if (auth.accessToken.isNotBlank() && auth.profile != null) {
                _currentProfile.value = auth.profile
                val bioOn = sessionStore.biometricEnabled.first()
                _biometricLocked.value = bioOn
                syncPortalData(quiet = true)
            }
            refreshPublicWebsite()
        }
    }

    fun dismissToast() { _toast.value = null }

    fun notifyUser(title: String, message: String = "", isError: Boolean = false) {
        _toast.value = UiToast(title = title, message = message, isError = isError)
    }

    fun openOnboardingTour() {
        _showOnboarding.value = true
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            sessionStore.markOnboardingSeen()
            _showOnboarding.value = false
        }
    }

    fun toggleDarkMode() {
        viewModelScope.launch { sessionStore.setDarkMode(!isDarkMode.value) }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            sessionStore.setBiometricEnabled(enabled)
            notifyUser(if (enabled) "Biometric Lock Enabled" else "Biometric Lock Disabled")
        }
    }

    fun unlockBiometric() {
        _biometricLocked.value = false
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { sessionStore.setNotificationsEnabled(enabled) }
    }

    fun changeAcademicSession(label: String) {
        viewModelScope.launch {
            sessionStore.setActiveAcademicSession(label)
            syncPortalData(quiet = true)
        }
    }

    // =========================================================================
    // PUBLIC WEBSITE ACTIONS
    // =========================================================================
    fun refreshPublicWebsite() {
        viewModelScope.launch {
            _isOffline.value = !hasInternetConnection()
            runCatching {
                val (gallery, isLive) = repo.fetchEventGalleryPublic()
                _publicGallery.value = gallery
                _isOffline.value = !isLive && !hasInternetConnection()
                _publicNotices.value = repo.fetchPublicNotices()
                val overrides = erpRepo.fetchAllCmsOverrides()
                _cmsOverrides.value = overrides
                _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(overrides["site.festival_theme"])
                val cmsLogo = overrides["site.crest_logo"]?.takeIf { it.startsWith("http", true) }
                _crestLogoUrl.value = cmsLogo ?: repo.fetchSiteCrestLogo()
            }
        }
    }

    fun submitInquiry(studentName: String, parentName: String, phone: String, applyingClass: String, prevSchool: String) {
        val err = AcademicLogic.validatePublicInquiry(studentName, parentName, phone, applyingClass)
        if (err != null) {
            notifyUser("Check Inquiry Form", err, isError = true)
            return
        }
        viewModelScope.launch {
            _inquiryBusy.value = true
            try {
                val created = repo.submitAdmissionInquiry(studentName, parentName, phone, applyingClass, prevSchool)
                _inquirySuccess.value = created
                notifyUser("Admission Inquiry Submitted", "Office team will contact $phone shortly.")
            } catch (e: Exception) {
                notifyUser("Inquiry Failed", e.message ?: "Unable to connect to Supabase.", isError = true)
            } finally {
                _inquiryBusy.value = false
            }
        }
    }

    fun clearInquirySuccess() { _inquirySuccess.value = null }

    fun verifyTc(lookupNo: String) {
        if (lookupNo.trim().length < 2) {
            notifyUser("Enter Admission or Roll No", "Please enter at least 2 characters.", isError = true)
            return
        }
        viewModelScope.launch {
            _tcBusy.value = true
            try {
                _tcResult.value = repo.verifyPublicTc(lookupNo)
            } catch (e: Exception) {
                notifyUser("Verification Failed", e.message ?: "Unable to verify with Supabase.", isError = true)
            } finally {
                _tcBusy.value = false
            }
        }
    }

    // =========================================================================
    // AUTHENTICATION
    // =========================================================================
    fun signIn(email: String, password: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _loginError.value = "Enter your school email and password."
            return
        }
        viewModelScope.launch {
            _loginBusy.value = true
            _loginError.value = null
            try {
                val profile = repo.signIn(email, password)
                _currentProfile.value = profile
                _biometricLocked.value = false
                syncPortalData(quiet = true)
                onSuccess()
            } catch (e: Exception) {
                _loginError.value = e.message ?: "Sign in failed."
            } finally {
                _loginBusy.value = false
            }
        }
    }

    fun clearLoginError() { _loginError.value = null }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            repo.signOut()
            _currentProfile.value = null
            _biometricLocked.value = false
            _students.value = emptyList()
            _attendance.value = emptyList()
            _homework.value = emptyList()
            _notices.value = emptyList()
            _marksRows.value = emptyList()
            _notifications.value = emptyList()
            onSignedOut()
        }
    }

    // =========================================================================
    // FULL SUPABASE <-> ROOM SYNC
    // =========================================================================
    fun syncPortalData(quiet: Boolean = false) {
        val profile = _currentProfile.value ?: return
        viewModelScope.launch {
            _isSyncing.value = true
            val online = hasInternetConnection()
            _isOffline.value = !online
            val sessionYear = activeSession.value.removePrefix("Session ").trim().ifBlank { "2026-27" }
            try {
                if (online) {
                    val flushed = runCatching { repo.flushPendingMutations() }.getOrDefault(0)
                    if (flushed > 0) {
                        notifyUser("Offline Changes Synced", "$flushed queued updates pushed to Supabase.")
                    }
                }
                coroutineScope {
                    val stuJob = async { runCatching { repo.fetchStudents() }.getOrElse { _students.value } }
                    val profJob = async { runCatching { repo.fetchProfiles() }.getOrElse { _profiles.value } }
                    val attJob = async { runCatching { repo.fetchAttendance() }.getOrElse { _attendance.value } }
                    val hwJob = async { runCatching { repo.fetchHomework() }.getOrElse { _homework.value } }
                    val notJob = async { runCatching { repo.fetchNotices() }.getOrElse { _notices.value } }
                    val mrkJob = async { runCatching { repo.fetchMarksForTerm(_selectedMarksTerm.value) }.getOrElse { _marksRows.value } }
                    val sylJob = async { runCatching { repo.fetchSyllabusTopics() }.getOrElse { _syllabusTopics.value } }
                    val ttJob = async { runCatching { repo.fetchTimetableSlots() }.getOrElse { _timetables.value } }
                    val prxJob = async { runCatching { repo.fetchProxyAssignments() }.getOrElse { _proxies.value } }
                    val evtJob = async { runCatching { repo.fetchEvents() }.getOrElse { _events.value } }
                    val feeRecJob = async { runCatching { repo.fetchFeeRecords() }.getOrElse { _feeRecords.value } }
                    val feeStrJob = async { runCatching { repo.fetchClassFeeStructures(sessionYear) }.getOrElse { _feeStructures.value } }
                    val feeAccJob = async { runCatching { repo.fetchStudentFeeAccounts(sessionYear) }.getOrElse { _feeAccounts.value } }
                    val feeTxJob = async { runCatching { repo.fetchFeeTransactions(sessionYear) }.getOrElse { _feeTransactions.value } }
                    val lvJob = async { runCatching { repo.fetchLeaveApplications() }.getOrElse { _leaves.value } }
                    val trJob = async { runCatching { repo.fetchTransportRoutes() }.getOrElse { _transportRoutes.value } }
                    val notifJob = async { runCatching { repo.fetchNotifications() }.getOrElse { _notifications.value } }
                    val sessJob = async { runCatching { repo.fetchAcademicSessions() }.getOrElse { _academicSessions.value } }
                    val pprJob = async { runCatching { repo.fetchSavedPapers() }.getOrElse { _savedPapers.value } }
                    val inqJob = async {
                        if (profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER) {
                            runCatching { repo.fetchInquiries() }.getOrElse { _inquiries.value }
                        } else emptyList()
                    }
                    val galJob = async { runCatching { repo.fetchEventGalleryPublic().first }.getOrElse { _publicGallery.value } }
                    val seatJob = async { runCatching { repo.fetchExamSeatingPlans() }.getOrElse { _seatingPlans.value } }
                    val pubJob = async { runCatching { repo.fetchExamPublishSettings(sessionYear) }.getOrElse { _publishSettings.value } }
                    val ldgJob = async { runCatching { repo.fetchTermLedger(sessionYear) }.getOrElse { _termLedger.value } }
                    val schemeJob = async { runCatching { erpRepo.fetchClassExamSchemes(sessionYear) }.getOrElse { _classExamSchemes.value } }
                    val evalJob = async { runCatching { erpRepo.fetchStudentEvaluationMeta(sessionYear) }.getOrElse { _studentEvalMeta.value } }
                    val assignJob = async { runCatching { erpRepo.fetchTeacherSubjectAssignments() }.getOrElse { _teacherAssignments.value } }
                    val examAuditJob = async { runCatching { erpRepo.fetchExamAuditLogs() }.getOrElse { _examAuditLogs.value } }
                    val archJob = async {
                        if (profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER) {
                            runCatching { erpRepo.fetchArchivedStudents() }.getOrElse { _archivedStudents.value }
                        } else emptyList()
                    }
                    val cmsJob = async { runCatching { erpRepo.fetchAllCmsOverrides() }.getOrElse { _cmsOverrides.value } }
                    val branchesJob = async { runCatching { erpRepo.loadBranches() }.getOrElse { _branches.value } }
                    val salaryJob = async { runCatching { erpRepo.loadSalaryProfiles() }.getOrElse { _salaryProfiles.value } }
                    val payrollJob = async { runCatching { erpRepo.loadPayrollLines() }.getOrElse { _payrollLines.value } }
                    val voucherJob = async { runCatching { erpRepo.loadManualVouchers() }.getOrElse { emptyList() } }
                    val gwCfgJob = async { runCatching { erpRepo.loadGatewayConfig() }.getOrElse { _gatewayConfig.value } }
                    val gwOrdJob = async { runCatching { erpRepo.loadGatewayOrders() }.getOrElse { _gatewayOrders.value } }
                    val bioDevJob = async { runCatching { erpRepo.loadBiometricDevices() }.getOrElse { _biometricDevices.value } }
                    val bioBindJob = async { runCatching { erpRepo.loadIdentityBindings() }.getOrElse { _identityBindings.value } }
                    val bioPunchJob = async { runCatching { erpRepo.loadBiometricPunches() }.getOrElse { _biometricPunches.value } }
                    val auditJob = async { runCatching { erpRepo.loadEnterpriseAuditLogs() }.getOrElse { _securityAuditLogs.value } }
                    val crestJob = async { runCatching { repo.fetchSiteCrestLogo() }.getOrElse { _crestLogoUrl.value } }

                    _students.value = AcademicLogic.sortStudentsNumerically(stuJob.await())
                    _profiles.value = profJob.await()
                    _attendance.value = attJob.await()
                    _homework.value = hwJob.await()
                    _notices.value = notJob.await()
                    _marksRows.value = mrkJob.await()
                    _syllabusTopics.value = sylJob.await()
                    _timetables.value = ttJob.await()
                    _proxies.value = prxJob.await()
                    _events.value = evtJob.await()
                    _feeRecords.value = feeRecJob.await()
                    _feeStructures.value = feeStrJob.await()
                    _feeAccounts.value = feeAccJob.await()
                    _feeTransactions.value = feeTxJob.await()
                    _leaves.value = lvJob.await()
                    _transportRoutes.value = trJob.await()
                    _academicSessions.value = sessJob.await()
                    _savedPapers.value = pprJob.await()
                    _inquiries.value = inqJob.await()
                    _publicGallery.value = galJob.await()
                    _seatingPlans.value = seatJob.await()
                    _publishSettings.value = pubJob.await()
                    _termLedger.value = ldgJob.await()
                    _classExamSchemes.value = schemeJob.await()
                    _studentEvalMeta.value = evalJob.await()
                    _teacherAssignments.value = assignJob.await()
                    _examAuditLogs.value = examAuditJob.await()
                    _archivedStudents.value = archJob.await()
                    val overrides = cmsJob.await()
                    _cmsOverrides.value = overrides
                    _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(overrides["site.festival_theme"])
                    val cmsLogo = overrides["site.crest_logo"]?.takeIf { it.startsWith("http", true) }
                    _crestLogoUrl.value = cmsLogo ?: crestJob.await()
                    _branches.value = branchesJob.await()
                    _salaryProfiles.value = salaryJob.await()
                    _payrollLines.value = payrollJob.await()
                    val manualVouchers = voucherJob.await()
                    val manualRefs = manualVouchers.map { it.referenceNo }.toSet()
                    val feeAutoVouchers = _feeRecords.value.filter { it.paidAmount > 0 && it.receiptNo !in manualRefs }.map { f ->
                        AccountingVoucher(
                            id = "fee-rec-${f.id}",
                            voucherNo = f.receiptNo,
                            voucherDate = f.paymentDate.ifBlank { f.createdAt.take(10) },
                            branchId = "branch-hq",
                            voucherType = "Receipt",
                            ledgerHead = "Tuition & Academic Fees (Exempt)",
                            partyName = "${f.studentName} (${f.className})",
                            hsnSacCode = "999293",
                            taxableAmount = f.paidAmount.toDouble(),
                            gstRate = 0,
                            supplyType = "Intra-State",
                            totalAmount = f.paidAmount.toDouble(),
                            paymentMode = f.paymentMode,
                            referenceNo = f.receiptNo,
                            narration = "Fee collection for ${f.feeMonth} · Roll ${f.studentRollNo}",
                            sourceSystem = "Fee Ledger",
                            createdBy = "Treasury Sync",
                            createdAt = f.createdAt,
                        )
                    }
                    _accountingVouchers.value = (manualVouchers + feeAutoVouchers).sortedByDescending { it.voucherDate }
                    _gatewayConfig.value = gwCfgJob.await()
                    _gatewayOrders.value = gwOrdJob.await()
                    _biometricDevices.value = bioDevJob.await()
                    _identityBindings.value = bioBindJob.await()
                    _biometricPunches.value = bioPunchJob.await()
                    _securityAuditLogs.value = auditJob.await()

                    val linked = AcademicLogic.findLinkedStudent(_students.value, profile)
                    val targeted = notifJob.await().filter {
                        AcademicLogic.isNotificationTargetedToUser(it, profile, linked)
                    }
                    _notifications.value = targeted
                    dispatchNewSystemAlerts(targeted)
                }

                _pendingMutationCount.value = repo.pendingOfflineCount()
                val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
                _lastSyncLabel.value = if (online) "Synced $timeStr" else "Offline Cache"
                if (online) sessionStore.updateLastSync(System.currentTimeMillis())
                if (!quiet) notifyUser("Cloud Sync Complete", if (online) "All tables refreshed from Supabase." else "Showing offline Room cache.")
            } catch (e: Exception) {
                if (!quiet) notifyUser("Sync Notice", e.message ?: "Using offline cache.", isError = true)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private fun dispatchNewSystemAlerts(list: List<NotificationItem>) {
        if (!notificationsEnabled.value) return
        val freshUnread = list.filter { it.unread && seenNotificationIds.add(it.id) }
        freshUnread.take(2).forEachIndexed { idx, item ->
            NotificationHelper.showLocalAlert(
                context = getApplication(),
                id = (item.id.hashCode() + idx),
                title = item.title,
                message = item.detail,
            )
        }
    }

    // =========================================================================
    // PORTAL ACTIONS
    // =========================================================================
    fun saveAttendance(rows: List<AttendanceRecord>, dateStr: String, className: String, section: String) {
        viewModelScope.launch {
            try {
                val synced = repo.saveAttendanceBatch(rows, dateStr, className, section)
                _pendingMutationCount.value = repo.pendingOfflineCount()
                syncPortalData(quiet = true)
                notifyUser(
                    if (synced) "Attendance Saved to Supabase" else "Attendance Saved Offline",
                    "${rows.size} student(s) updated for $className-$section ($dateStr).",
                )
            } catch (e: Exception) {
                notifyUser("Save Failed", e.message ?: "Unable to save attendance.", isError = true)
            }
        }
    }

    fun addHomework(
        title: String,
        description: String,
        className: String,
        section: String,
        subject: String,
        dueDate: String,
        pendingAttachment: Triple<String, ByteArray, String>? = null,
    ) {
        val teacherName = _currentProfile.value?.userName ?: "Faculty"
        viewModelScope.launch {
            try {
                val attachments = if (pendingAttachment != null) {
                    listOf(repo.uploadHomeworkAttachment(pendingAttachment.first, pendingAttachment.second, pendingAttachment.third))
                } else emptyList()
                val synced = repo.createHomework(title, description, className, section, subject, teacherName, dueDate, attachments)
                _pendingMutationCount.value = repo.pendingOfflineCount()
                syncPortalData(quiet = true)
                notifyUser(if (synced) "Homework Assigned" else "Homework Queued Offline", "$subject · $className-$section")
            } catch (e: Exception) {
                notifyUser("Failed to Assign Homework", e.message ?: "Error saving homework.", isError = true)
            }
        }
    }

    fun deleteHomework(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteHomework(id); syncPortalData(quiet = true) }
                .onFailure { notifyUser("Delete Failed", it.message ?: "", isError = true) }
        }
    }

    fun addNotice(title: String, audience: String, priority: String) {
        val issuedBy = _currentProfile.value?.userName ?: "Principal"
        viewModelScope.launch {
            try {
                val synced = repo.createNotice(title, audience, priority, issuedBy)
                syncPortalData(quiet = true)
                notifyUser(if (synced) "Notice Broadcasted" else "Notice Queued Offline", title)
            } catch (e: Exception) {
                notifyUser("Notice Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteNotice(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteNotice(id); syncPortalData(quiet = true) }
        }
    }

    fun addStudent(
        admissionNo: String,
        rollNo: String,
        name: String,
        className: String,
        section: String,
        guardianName: String,
        mobile: String,
        house: String,
        address: String,
    ) {
        viewModelScope.launch {
            try {
                repo.createStudent(
                    admissionNo = admissionNo,
                    rollNo = rollNo,
                    name = name,
                    className = className,
                    section = section,
                    guardianName = guardianName,
                    mobile = mobile,
                    fatherName = guardianName,
                    house = house,
                    address = address,
                    academicSession = activeSession.value,
                )
                syncPortalData(quiet = true)
                notifyUser("Student Enrolled", "$name ($className-$section) added to Supabase.")
            } catch (e: Exception) {
                notifyUser("Enroll Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun updateStudent(id: String, name: String, rollNo: String, className: String, section: String, guardian: String, mobile: String, feeStatus: String, house: String) {
        viewModelScope.launch {
            try {
                repo.updateStudent(
                    id,
                    JSONObject().apply {
                        put("name", name)
                        put("roll_no", rollNo)
                        put("class_name", className)
                        put("section", section)
                        put("guardian_name", guardian)
                        put("mobile", mobile)
                        put("fee_status", feeStatus)
                        put("house", house)
                    },
                )
                syncPortalData(quiet = true)
                notifyUser("Student Updated", "$name saved successfully.")
            } catch (e: Exception) {
                notifyUser("Update Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun issueStudentTc(id: String, studentName: String) {
        viewModelScope.launch {
            try {
                repo.issueTcForStudent(id)
                syncPortalData(quiet = true)
                notifyUser("TC Issued", "$studentName moved to TC Issued archive.")
            } catch (e: Exception) {
                notifyUser("TC Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun importStudentsFromCsv(csvText: String) {
        val rows = AcademicLogic.parseCsv(csvText)
        if (rows.size < 2) {
            notifyUser("Import Error", "CSV needs a header row and at least 1 student row.", isError = true)
            return
        }
        viewModelScope.launch {
            var count = 0
            try {
                rows.drop(1).forEach { cols ->
                    if (cols.size >= 5 && cols[2].isNotBlank()) {
                        repo.createStudent(
                            admissionNo = cols.getOrElse(0) { "" },
                            rollNo = cols.getOrElse(1) { "${count + 1}" },
                            name = cols[2],
                            className = cols.getOrElse(3) { "Class 10" },
                            section = cols.getOrElse(4) { "A" },
                            guardianName = cols.getOrElse(5) { "Parent" },
                            mobile = cols.getOrElse(6) { "9999999999" },
                            fatherName = cols.getOrElse(5) { "Parent" },
                            house = cols.getOrElse(7) { "Nalanda" },
                            address = cols.getOrElse(8) { "" },
                            academicSession = activeSession.value,
                        )
                        count++
                    }
                }
                syncPortalData(quiet = true)
                notifyUser("Bulk Import Complete", "$count student(s) added to Supabase.")
            } catch (e: Exception) {
                notifyUser("Bulk Import Partial", "Imported $count rows. ${e.message}", isError = true)
            }
        }
    }

    fun selectMarksTerm(term: String) {
        _selectedMarksTerm.value = term
        viewModelScope.launch {
            runCatching { _marksRows.value = repo.fetchMarksForTerm(term) }
        }
    }

    fun saveMarksBatch(rows: List<MarksEntryRow>, subject: String, term: String) {
        viewModelScope.launch {
            try {
                val synced = repo.upsertExamMarks(rows, subject, term)
                syncPortalData(quiet = true)
                notifyUser(if (synced) "Marks Saved" else "Marks Queued Offline", "$subject ($term) saved.")
            } catch (e: Exception) {
                notifyUser("Save Marks Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun addSyllabusTopic(className: String, subject: String, chapterNo: Int, title: String, targetDate: String) {
        viewModelScope.launch {
            try {
                repo.saveSyllabusTopic(className, subject, chapterNo, title, targetDate)
                syncPortalData(quiet = true)
                notifyUser("Chapter Added", "Ch. $chapterNo: $title")
            } catch (e: Exception) {
                notifyUser("Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun cycleSyllabusStatus(topic: SyllabusTopicRecord) {
        val next = when (topic.status) {
            "Pending" -> "In Progress"
            "In Progress" -> "Completed"
            else -> "Pending"
        }
        viewModelScope.launch {
            runCatching { repo.updateSyllabusStatus(topic.id, next); syncPortalData(quiet = true) }
        }
    }

    fun deleteSyllabusTopic(id: String) {
        viewModelScope.launch { runCatching { repo.deleteSyllabusTopic(id); syncPortalData(quiet = true) } }
    }

    fun addTimetableSlot(className: String, day: String, period: Int, start: String, end: String, subject: String, teacherName: String) {
        viewModelScope.launch {
            try {
                repo.createTimetableSlot(className, day, period, start, end, subject, teacherName)
                syncPortalData(quiet = true)
                notifyUser("Period Added", "$className · $day Period $period ($subject)")
            } catch (e: Exception) {
                notifyUser("Timetable Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun assignProxy(date: String, className: String, period: Int, subject: String, absentTeacher: String, subTeacher: String) {
        viewModelScope.launch {
            try {
                repo.createProxyAssignment(date, className, period, subject, absentTeacher, subTeacher)
                syncPortalData(quiet = true)
                notifyUser("Proxy Assigned", "$subTeacher covering $className Period $period")
            } catch (e: Exception) {
                notifyUser("Proxy Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun acknowledgeProxy(id: String) {
        viewModelScope.launch { runCatching { repo.updateProxyStatus(id, "Acknowledged"); syncPortalData(quiet = true) } }
    }

    fun addEvent(title: String, date: String, category: String, description: String) {
        viewModelScope.launch {
            try {
                repo.createEvent(title, date, category, description)
                syncPortalData(quiet = true)
                notifyUser("Event Scheduled", "$title ($date)")
            } catch (e: Exception) {
                notifyUser("Event Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteEvent(id: String) {
        viewModelScope.launch { runCatching { repo.deleteEvent(id); syncPortalData(quiet = true) } }
    }

    fun collectFee(student: StudentRecord, months: String, amount: Int, mode: String, remarks: String, onReceipt: (FeeTransaction) -> Unit) {
        val sessionYear = activeSession.value.removePrefix("Session ").trim().ifBlank { "2026-27" }
        val collector = _currentProfile.value?.userName ?: "Principal"
        viewModelScope.launch {
            try {
                val tx = repo.collectFeePayment(student, sessionYear, months, amount, mode, remarks, collector)
                syncPortalData(quiet = true)
                notifyUser("Fee Collected (${tx.receiptNo})", "${AcademicLogic.formatInr(amount)} received from ${student.name}")
                onReceipt(tx)
            } catch (e: Exception) {
                notifyUser("Payment Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun submitLeave(fromDate: String, toDate: String, reason: String) {
        val p = _currentProfile.value ?: return
        val linked = AcademicLogic.findLinkedStudent(_students.value, p)
        viewModelScope.launch {
            try {
                repo.submitLeaveApplication(
                    applicantName = p.userName,
                    applicantEmail = p.email,
                    applicantRole = if (p.role == UserRole.STUDENT) "student" else "teacher",
                    className = linked?.className ?: p.assignedClass ?: "General",
                    fromDate = fromDate,
                    toDate = toDate,
                    reason = reason,
                )
                syncPortalData(quiet = true)
                notifyUser("Leave Application Submitted", "From $fromDate to $toDate")
            } catch (e: Exception) {
                notifyUser("Leave Submit Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun reviewLeave(id: String, status: String) {
        val reviewer = _currentProfile.value?.userName ?: "Authority"
        viewModelScope.launch {
            runCatching {
                repo.updateLeaveStatus(id, status, reviewer)
                syncPortalData(quiet = true)
                notifyUser("Leave $status", "Updated by $reviewer")
            }.onFailure { notifyUser("Review Failed", it.message ?: "", isError = true) }
        }
    }

    fun updateInquiryStatus(id: String, status: String) {
        viewModelScope.launch {
            runCatching { repo.updateInquiryStatus(id, status); syncPortalData(quiet = true) }
        }
    }

    fun addTransportRoute(routeName: String, vehicle: String, driver: String, phone: String, stopsCsv: String, morning: String, afternoon: String) {
        viewModelScope.launch {
            try {
                val stops = stopsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                repo.createTransportRoute(routeName, vehicle, driver, phone, stops, morning, afternoon)
                syncPortalData(quiet = true)
                notifyUser("Route Added", routeName)
            } catch (e: Exception) {
                notifyUser("Route Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun updateTransportStatus(id: String, status: String) {
        viewModelScope.launch { runCatching { repo.updateTransportStatus(id, status); syncPortalData(quiet = true) } }
    }

    fun uploadGalleryImage(title: String, category: String, date: String, desc: String, bytes: ByteArray, fileName: String, mime: String) {
        viewModelScope.launch {
            try {
                repo.uploadGalleryPhoto(title, category, date, desc, bytes, fileName, mime)
                syncPortalData(quiet = true)
                notifyUser("Photo Published", "$title added to Campus Moments Gallery.")
            } catch (e: Exception) {
                notifyUser("Gallery Upload Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteGalleryPhoto(id: String) {
        viewModelScope.launch { runCatching { repo.deleteGalleryItem(id); syncPortalData(quiet = true) } }
    }

    fun generateAndPreviewPaper(
        examTitle: String,
        className: String,
        subject: String,
        totalMarks: Int,
        durationMins: Int,
        difficulty: String,
        bilingual: Boolean,
        prompt: String,
        onGenerated: (GeneratedQuestionPaper) -> Unit,
    ) {
        val paper = PaperBuilder.buildQuestionPaper(
            examTitle = examTitle,
            className = className,
            subject = subject,
            totalMarks = totalMarks,
            durationMinutes = durationMins,
            difficulty = difficulty,
            bilingual = bilingual,
            prompt = prompt,
            session = activeSession.value,
        )
        onGenerated(paper)
    }

    fun savePaperToCloud(paper: GeneratedQuestionPaper, prompt: String) {
        viewModelScope.launch {
            try {
                repo.saveQuestionPaper(paper, prompt)
                syncPortalData(quiet = true)
                notifyUser("Saved to Paper Library", "${paper.id} saved in Supabase.")
            } catch (e: Exception) {
                notifyUser("Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteSavedPaper(id: String) {
        viewModelScope.launch { runCatching { repo.deleteQuestionPaper(id); syncPortalData(quiet = true) } }
    }

    fun createUserAccount(fullName: String, email: String, password: String, role: UserRole, dept: String) {
        viewModelScope.launch {
            try {
                val needsConfirm = repo.createUserAccount(fullName, email, password, role, dept)
                syncPortalData(quiet = true)
                notifyUser(
                    "Account Provisioned",
                    if (needsConfirm) "$email created (email confirmation may be required by Supabase Auth)." else "$email ready for immediate login.",
                )
            } catch (e: Exception) {
                notifyUser("Account Creation Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun assignClassTeacher(profileId: String, className: String?) {
        viewModelScope.launch {
            runCatching {
                repo.assignClassTeacher(profileId, className)
                syncPortalData(quiet = true)
                notifyUser("Class Teacher Updated", className ?: "Unassigned")
            }
        }
    }

    fun markNotificationRead(id: String) {
        _notifications.value = _notifications.value.map { if (it.id == id) it.copy(unread = false) else it }
        viewModelScope.launch { runCatching { repo.markNotificationRead(id) } }
    }

    fun sendAiMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val now = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val userMsg = ChatMessage(id = "u-${System.currentTimeMillis()}", sender = "user", text = trimmed, timestamp = now)
        val replyText = AiSahayakEngine.answerQuery(
            query = trimmed,
            role = _currentProfile.value?.role,
            profile = _currentProfile.value,
            students = _students.value,
            attendance = _attendance.value,
            homework = _homework.value,
            notices = _notices.value,
            inquiries = _inquiries.value,
            events = _events.value,
        )
        val botMsg = ChatMessage(id = "a-${System.currentTimeMillis() + 1}", sender = "assistant", text = replyText, timestamp = now)
        _aiMessages.value = _aiMessages.value + userMsg + botMsg
    }

    fun verifyPublicReportCard(sessionYear: String, className: String, rollNo: String) {
        if (rollNo.trim().isBlank()) {
            notifyUser("Enter Roll Number", "Please provide student roll number.", isError = true)
            return
        }
        viewModelScope.launch {
            _reportVerifyBusy.value = true
            try {
                _reportVerifyResult.value = erpRepo.fetchPublicReportCardVerification(sessionYear, className, rollNo)
            } catch (e: Exception) {
                notifyUser("Verification Failed", e.message ?: "Unable to verify report card.", isError = true)
            } finally {
                _reportVerifyBusy.value = false
            }
        }
    }

    // =========================================================================
    // DESIGNER CMS & FESTIVAL STUDIO
    // =========================================================================
    fun saveCmsOverride(key: String, value: String, type: String = "text") {
        val actor = _currentProfile.value?.userName ?: "Designer"
        viewModelScope.launch {
            try {
                erpRepo.upsertCmsOverride(key, value, type, actor)
                val next = _cmsOverrides.value.toMutableMap().apply { put(key, value) }
                _cmsOverrides.value = next
                if (key == "site.crest_logo" && value.startsWith("http", true)) _crestLogoUrl.value = value
                if (key == "site.festival_theme") _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(value)
                notifyUser("CMS Saved", "$key updated live.")
            } catch (e: Exception) {
                notifyUser("CMS Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun setFestivalThemeMode(mode: String) = saveCmsOverride("site.festival_theme", mode, "meta")

    fun uploadCmsCrestLogo(fileName: String, bytes: ByteArray, mime: String) {
        val actor = _currentProfile.value?.userName ?: "Designer"
        viewModelScope.launch {
            try {
                val url = erpRepo.uploadCmsCrestLogo(fileName, bytes, mime, actor)
                _crestLogoUrl.value = url
                _cmsOverrides.value = _cmsOverrides.value + ("site.crest_logo" to url)
                notifyUser("Crest Logo Updated", "Synced across website and app.")
            } catch (e: Exception) {
                notifyUser("Logo Upload Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun resetAllCmsOverrides() {
        viewModelScope.launch {
            try {
                FestivalThemeEngine.CMS_EDITABLE_TEXT_FIELDS.forEach { (k, _, _) -> erpRepo.deleteCmsOverride(k) }
                erpRepo.deleteCmsOverride("site.festival_theme")
                erpRepo.deleteCmsOverride("site.crest_logo")
                refreshPublicWebsite()
                notifyUser("CMS Reset", "Restored default text, crest, and festival calendar.")
            } catch (e: Exception) {
                notifyUser("Reset Failed", e.message ?: "", isError = true)
            }
        }
    }

    // =========================================================================
    // SECTION 17 EXAM ENGINE ACTIONS
    // =========================================================================
    fun saveExamScheme(scheme: ClassExamSchemeRecord) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.upsertClassExamScheme(scheme.copy(createdBy = actor.email))
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Saved ${scheme.subjectName} (${scheme.examTerm}) max marks scheme", scheme.className)
                syncPortalData(quiet = true)
                notifyUser("Scheme Updated", "${scheme.className} · ${scheme.subjectName}")
            } catch (e: Exception) {
                notifyUser("Scheme Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun saveTermLedgerBatch(rows: List<TermLedgerEntryRecord>, className: String, term: String, subjectName: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.upsertTermLedgerRows(rows, actor.userName)
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Saved $subjectName marks ($term) for ${rows.size} students", className)
                syncPortalData(quiet = true)
                notifyUser("Ledger Saved", "$subjectName ($term) synced to Supabase.")
            } catch (e: Exception) {
                notifyUser("Ledger Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun submitTeacherSubject(className: String, subjectName: String, isSubmitted: Boolean) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.upsertTeacherSubjectAssignment(actor.email, actor.userName, className, subjectName, isSubmitted)
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, if (isSubmitted) "Submitted $subjectName for Dhadha" else "Reopened $subjectName", className)
                syncPortalData(quiet = true)
                notifyUser(if (isSubmitted) "Subject Submitted" else "Subject Reopened", "$className · $subjectName")
            } catch (e: Exception) {
                notifyUser("Submit Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun updateExamWorkflow(
        sessionYear: String,
        className: String,
        examTerm: String,
        workflowStage: String,
        resultStatus: String,
        isLocked: Boolean,
        objectionNote: String? = null,
        publishAt: String? = null,
    ) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.upsertExamPublishSetting(
                    sessionYear = sessionYear,
                    className = className,
                    examTerm = examTerm,
                    workflowStage = workflowStage,
                    resultStatus = resultStatus,
                    publishAt = publishAt,
                    isLocked = isLocked,
                    principalObjectionNote = objectionNote,
                    publishedByCt = if (workflowStage == "8_PUBLISHED") actor.userName else null,
                )
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Workflow -> $workflowStage ($resultStatus)${if (!objectionNote.isNullOrBlank()) " · Note: $objectionNote" else ""}", className)
                syncPortalData(quiet = true)
                notifyUser("Workflow Updated", "$className · $examTerm -> $workflowStage")
            } catch (e: Exception) {
                notifyUser("Workflow Update Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun resetSubjectPin(sessionYear: String, className: String, subjectName: String, pin: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.resetSubjectPinForClass(sessionYear, className, subjectName, pin)
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Updated 4-digit PIN for $subjectName", className)
                syncPortalData(quiet = true)
                notifyUser("PIN Updated", "$className · $subjectName PIN saved.")
            } catch (e: Exception) {
                notifyUser("PIN Error", e.message ?: "", isError = true)
            }
        }
    }

    fun assignSubjectTeacher(email: String, name: String, className: String, subjectName: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.upsertTeacherSubjectAssignment(email, name, className, subjectName, false)
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Assigned $name ($subjectName) to $className", className)
                syncPortalData(quiet = true)
                notifyUser("Teacher Assigned", "$name -> $className ($subjectName)")
            } catch (e: Exception) {
                notifyUser("Assignment Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun removeSubjectTeacherAssignment(id: String) {
        viewModelScope.launch {
            runCatching { erpRepo.deleteTeacherSubjectAssignment(id); syncPortalData(quiet = true) }
        }
    }

    fun saveStudentEvalMetaBatch(rows: List<StudentEvaluationMetaRecord>, className: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.upsertStudentEvaluationMeta(rows)
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Saved co-scholastic & attendance meta (${rows.size} students)", className)
                syncPortalData(quiet = true)
                notifyUser("Evaluation Saved", "$className co-scholastic & remarks saved.")
            } catch (e: Exception) {
                notifyUser("Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun applyGraceSuggestions(
        sessionYear: String,
        className: String,
        examTerm: String,
        suggestions: List<GraceSuggestion>,
        existingLedger: List<TermLedgerEntryRecord>,
    ) {
        val actor = _currentProfile.value ?: return
        if (suggestions.isEmpty()) return
        viewModelScope.launch {
            try {
                val upserts = suggestions.map { sug ->
                    val cur = existingLedger.firstOrNull {
                        ExamEngineLogic.normalizeRoll(it.studentRollNo) == ExamEngineLogic.normalizeRoll(sug.studentRollNo) &&
                            it.subjectName.equals(sug.subjectName, true) && it.examTerm == examTerm && it.className == className
                    }
                    val newGrace = (cur?.graceMarks ?: 0.0) + sug.graceNeeded
                    TermLedgerEntryRecord(
                        sessionYear = sessionYear,
                        className = className,
                        section = cur?.section ?: "A",
                        examTerm = examTerm,
                        studentRollNo = sug.studentRollNo,
                        studentName = sug.studentName,
                        subjectName = sug.subjectName,
                        writtenMarks = cur?.writtenMarks ?: 0.0,
                        oralMarks = cur?.oralMarks ?: 0.0,
                        practicalMarks = cur?.practicalMarks ?: 0.0,
                        graceMarks = newGrace,
                        isSupplementary = cur?.isSupplementary ?: false,
                        totalMarks = (cur?.writtenMarks ?: 0.0) + (cur?.oralMarks ?: 0.0) + (cur?.practicalMarks ?: 0.0) + newGrace,
                        isAbsent = cur?.isAbsent ?: false,
                    )
                }
                erpRepo.upsertTermLedgerRows(upserts, actor.userName)
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Applied 1-click grace marks to ${upserts.size} borderline entries", className)
                syncPortalData(quiet = true)
                notifyUser("Grace Applied", "Updated ${upserts.size} borderline subject entries.")
            } catch (e: Exception) {
                notifyUser("Grace Update Failed", e.message ?: "", isError = true)
            }
        }
    }

    // =========================================================================
    // ENTERPRISE ERP ACTIONS (BRANCHES, PAYROLL, ACCOUNTING, GATEWAY, BIO)
    // =========================================================================
    fun setActiveBranch(id: String) { _activeBranchId.value = id }

    fun saveBranch(branch: SchoolBranch) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _branches.value = erpRepo.saveBranch(branch, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Branch Saved", branch.name)
            } catch (e: Exception) {
                notifyUser("Branch Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteBranch(id: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _branches.value = erpRepo.deleteBranch(id, actor)
                if (_activeBranchId.value == id) _activeBranchId.value = "branch-hq"
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Branch Removed")
            } catch (e: Exception) {
                notifyUser("Cannot Remove Branch", e.message ?: "", isError = true)
            }
        }
    }

    fun saveSalaryProfile(salaryProfile: StaffSalaryProfile) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _salaryProfiles.value = erpRepo.saveSalaryProfile(salaryProfile, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Salary Profile Saved", salaryProfile.staffName)
            } catch (e: Exception) {
                notifyUser("Salary Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun generatePayrollRun(monthKey: String, branchId: String, lwpByStaffId: Map<String, Int>) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                val staffProfiles = _profiles.value.filter { it.role != UserRole.STUDENT }
                val configuredById = _salaryProfiles.value.associateBy { it.staffId }
                val lines = staffProfiles.map { staff ->
                    val sp = configuredById[staff.id] ?: EnterpriseErpLogic.defaultSalaryProfile(staff, branchId)
                    EnterpriseErpLogic.calculatePayrollLine(
                        profile = sp,
                        monthKey = monthKey,
                        workingDays = 26,
                        lwpDays = lwpByStaffId[staff.id] ?: 0,
                    )
                }
                _payrollLines.value = erpRepo.savePayrollRunLines(lines, monthKey, branchId, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Payroll Run Generated", "$monthKey · ${lines.size} staff members")
            } catch (e: Exception) {
                notifyUser("Payroll Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun updatePayrollStatus(lineId: String, status: String, utr: String? = null) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _payrollLines.value = erpRepo.updatePayrollLineStatus(lineId, status, actor, utr)
                syncPortalData(quiet = true)
                notifyUser("Payroll $status", if (status == "Disbursed") "Voucher posted to Accounting." else "Approved for bank transfer.")
            } catch (e: Exception) {
                notifyUser("Payroll Update Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun postAccountingVoucher(
        voucherNo: String,
        voucherDate: String,
        voucherType: String,
        ledgerHead: String,
        partyName: String,
        partyGstin: String?,
        hsnSacCode: String,
        taxableAmount: Double,
        gstRate: Int,
        supplyType: String,
        paymentMode: String,
        referenceNo: String,
        narration: String,
    ) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.postAccountingVoucher(
                    voucherNo, voucherDate, _activeBranchId.value, voucherType, ledgerHead, partyName,
                    partyGstin, hsnSacCode, taxableAmount, gstRate, supplyType, paymentMode, referenceNo, narration, "Manual", actor,
                )
                syncPortalData(quiet = true)
                notifyUser("Voucher Posted", "$voucherNo ($voucherType) saved with GST split.")
            } catch (e: Exception) {
                notifyUser("Voucher Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteAccountingVoucher(id: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                erpRepo.deleteAccountingVoucher(id, actor)
                syncPortalData(quiet = true)
                notifyUser("Voucher Deleted")
            } catch (e: Exception) {
                notifyUser("Delete Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun saveGatewayConfig(config: PaymentGatewayConfig) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _gatewayConfig.value = erpRepo.saveGatewayConfig(config, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Gateway Config Saved", "${config.provider} · ${config.upiVpa}")
            } catch (e: Exception) {
                notifyUser("Config Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun createGatewayOrder(student: StudentRecord, feeMonths: String, baseAmount: Double, rail: String, onCreated: (GatewayOrderRecord) -> Unit = {}) {
        val actor = _currentProfile.value ?: return
        val cfg = _gatewayConfig.value
        val fee = kotlin.math.round(baseAmount * (cfg.convenienceFeePct / 100.0) * 100.0) / 100.0
        val order = GatewayOrderRecord(
            id = "ord-${System.currentTimeMillis()}",
            orderId = "SSVM-ORD-${System.currentTimeMillis().toString().takeLast(6)}",
            branchId = _activeBranchId.value,
            studentId = student.id,
            studentName = student.name,
            rollNo = student.rollNo,
            className = student.className,
            feeMonths = feeMonths,
            baseAmount = baseAmount,
            convenienceFee = fee,
            totalPayable = baseAmount + fee,
            rail = rail,
            provider = cfg.provider,
            gatewayTxnId = "TXN${System.currentTimeMillis().toString().takeLast(8)}",
            status = "Initiated",
            createdAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date()),
        )
        viewModelScope.launch {
            try {
                _gatewayOrders.value = erpRepo.createGatewayOrder(order, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Order Created (${order.orderId})", "₹${order.totalPayable.toInt()} ready for $rail.")
                onCreated(order)
            } catch (e: Exception) {
                notifyUser("Order Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun reconcileGatewayOrder(order: GatewayOrderRecord, utrNo: String) {
        val actor = _currentProfile.value ?: return
        val sessionYear = activeSession.value.removePrefix("Session ").trim().ifBlank { "2026-27" }
        val stu = _students.value.firstOrNull { it.id == order.studentId }
        viewModelScope.launch {
            try {
                val (orders, receipt) = erpRepo.reconcileGatewayOrder(order, utrNo, stu, sessionYear, actor)
                _gatewayOrders.value = orders
                syncPortalData(quiet = true)
                notifyUser("Settled ($receipt)", "Fee Ledger + Accounting Receipt updated.")
            } catch (e: Exception) {
                notifyUser("Reconcile Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun saveBiometricDevice(device: BiometricDevice) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _biometricDevices.value = erpRepo.saveBiometricDevice(device, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Device Registered", device.deviceCode)
            } catch (e: Exception) {
                notifyUser("Device Save Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun saveIdentityBinding(binding: IdentityTokenBinding) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _identityBindings.value = erpRepo.saveIdentityBinding(binding, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Credential Bound", binding.holderName)
            } catch (e: Exception) {
                notifyUser("Binding Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun syncBiometricPunches(rawText: String) {
        val actor = _currentProfile.value ?: return
        val parsed = EnterpriseErpLogic.parseBiometricDeviceLog(rawText)
        if (parsed.isEmpty()) {
            notifyUser("Invalid Punch Log", "Format: DEVICE_CODE, RFID_OR_BIO_ID, YYYY-MM-DD HH:MM, IN|OUT", isError = true)
            return
        }
        viewModelScope.launch {
            try {
                val (events, syncedCount) = erpRepo.syncBiometricPunchesToAttendance(
                    rawPunches = parsed,
                    bindings = _identityBindings.value,
                    students = _students.value,
                    branchId = _activeBranchId.value,
                    actor = actor,
                )
                _biometricPunches.value = events
                syncPortalData(quiet = true)
                notifyUser("Biometric Sync Complete", "${parsed.size} punches processed; $syncedCount student attendance saved.")
            } catch (e: Exception) {
                notifyUser("Biometric Sync Failed", e.message ?: "", isError = true)
            }
        }
    }

    // =========================================================================
    // SECONDARY PARITY: CLASS FEE STRUCTURE, ARCHIVE RESTORE, SEATING PLAN
    // =========================================================================
    fun saveClassFeeStructure(className: String, monthlyTuition: Int, examFee: Int, annualCharges: Int) {
        val sessionYear = activeSession.value.removePrefix("Session ").trim().ifBlank { "2026-27" }
        viewModelScope.launch {
            try {
                erpRepo.upsertClassFeeStructure(sessionYear, className, monthlyTuition, examFee, annualCharges)
                syncPortalData(quiet = true)
                notifyUser("Fee Structure Updated", "$className · ₹$monthlyTuition/month")
            } catch (e: Exception) {
                notifyUser("Fee Update Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun restoreArchivedStudent(id: String, name: String) {
        viewModelScope.launch {
            try {
                erpRepo.restoreStudent(id)
                syncPortalData(quiet = true)
                notifyUser("Student Restored", "$name returned to Active Directory.")
            } catch (e: Exception) {
                notifyUser("Restore Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun createZigzagSeatingPlan(examName: String, examDate: String, roomNumber: String, classA: String, classB: String) {
        val stuA = _students.value.filter { it.className == classA }
        val stuB = _students.value.filter { it.className == classB }
        if (stuA.isEmpty() && stuB.isEmpty()) {
            notifyUser("No Students Found", "No students enrolled in $classA or $classB.", isError = true)
            return
        }
        viewModelScope.launch {
            try {
                erpRepo.createZigzagSeatingPlan(examName, examDate, roomNumber, classA, classB, stuA, stuB)
                syncPortalData(quiet = true)
                notifyUser("Seating Plan Created", "$roomNumber · $classA & $classB")
            } catch (e: Exception) {
                notifyUser("Seating Plan Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteSeatingPlan(id: String) {
        viewModelScope.launch {
            runCatching { erpRepo.deleteSeatingPlan(id); syncPortalData(quiet = true) }
        }
    }

    private fun hasInternetConnection(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
