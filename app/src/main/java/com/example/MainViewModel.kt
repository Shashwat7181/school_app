/*
 * SARASWATI Smart School OS
 * Developed & Authored by Shashwat Mishra
 */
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
import com.example.utils.EnterpriseErpLogic
import com.example.utils.ExamEngineLogic
import com.example.utils.FestivalThemeEngine
import com.example.utils.NotificationHelper
import com.example.utils.PaperBuilder
import com.example.utils.SmartHelpDeskEngine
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

    private val _customPages = MutableStateFlow<List<CustomPageRecord>>(emptyList())
    val customPages: StateFlow<List<CustomPageRecord>> = _customPages.asStateFlow()

    private val _importantDownloads = MutableStateFlow(com.example.utils.ImportantDownloadsEngine.STARTER_DOWNLOADS)
    val importantDownloads: StateFlow<List<ImportantDownloadRecord>> = _importantDownloads.asStateFlow()

    private val _busyDownloadId = MutableStateFlow<String?>(null)
    val busyDownloadId: StateFlow<String?> = _busyDownloadId.asStateFlow()

    private val _downloadUploadBusy = MutableStateFlow(false)
    val downloadUploadBusy: StateFlow<Boolean> = _downloadUploadBusy.asStateFlow()

    private val _topperAlumni = MutableStateFlow(com.example.utils.CampusExtensionsEngine.DEFAULT_TOPPERS_ALUMNI)
    val topperAlumni: StateFlow<List<TopperAlumniRecord>> = _topperAlumni.asStateFlow()

    private val _ptmSlots = MutableStateFlow(com.example.utils.CampusExtensionsEngine.DEFAULT_PTM_SLOTS)
    val ptmSlots: StateFlow<List<PtmSlotRecord>> = _ptmSlots.asStateFlow()

    private val _libraryBooks = MutableStateFlow(com.example.utils.CampusExtensionsEngine.DEFAULT_LIBRARY_BOOKS)
    val libraryBooks: StateFlow<List<LibraryBookRecord>> = _libraryBooks.asStateFlow()

    private val _libraryLoans = MutableStateFlow(com.example.utils.CampusExtensionsEngine.DEFAULT_LIBRARY_LOANS)
    val libraryLoans: StateFlow<List<LibraryLoanRecord>> = _libraryLoans.asStateFlow()

    private val _certificates = MutableStateFlow(com.example.utils.CampusExtensionsEngine.DEFAULT_CERTIFICATES)
    val certificates: StateFlow<List<CertificateIssueRecord>> = _certificates.asStateFlow()

    private val _busyCertificateId = MutableStateFlow<String?>(null)
    val busyCertificateId: StateFlow<String?> = _busyCertificateId.asStateFlow()

    private val _designerPublicStudioMode = MutableStateFlow(false)
    val designerPublicStudioMode: StateFlow<Boolean> = _designerPublicStudioMode.asStateFlow()

    private val _designerToolbarOpen = MutableStateFlow(true)
    val designerToolbarOpen: StateFlow<Boolean> = _designerToolbarOpen.asStateFlow()

    private val _requestedPortalView = MutableStateFlow<NavView?>(null)
    val requestedPortalView: StateFlow<NavView?> = _requestedPortalView.asStateFlow()

    private val _helpDeskMessages = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                id = "welcome",
                sender = "assistant",
                text = "Namaste! Main SARASWATI Smart Help Desk hoon. Attendance, Fees, Homework, Admissions ya TC Verification ke baare me poochhein.",
                timestamp = "Now",
            )
        )
    )
    val helpDeskMessages: StateFlow<List<ChatMessage>> = _helpDeskMessages.asStateFlow()

    private val seenNotificationIds = mutableSetOf<String>()

    // Enterprise Core Engine StateFlows
    private val _queuedOperations = MutableStateFlow<List<com.example.enterprise.QueuedOperationRecord>>(emptyList())
    val queuedOperations: StateFlow<List<com.example.enterprise.QueuedOperationRecord>> = _queuedOperations.asStateFlow()

    private val _syncConflicts = MutableStateFlow<List<com.example.enterprise.SyncConflictRecord>>(emptyList())
    val syncConflicts: StateFlow<List<com.example.enterprise.SyncConflictRecord>> = _syncConflicts.asStateFlow()

    private val _showOfflineQueueModal = MutableStateFlow(false)
    val showOfflineQueueModal: StateFlow<Boolean> = _showOfflineQueueModal.asStateFlow()

    private val _documentVerifications = MutableStateFlow<List<com.example.enterprise.DocumentVerificationRecord>>(emptyList())
    val documentVerifications: StateFlow<List<com.example.enterprise.DocumentVerificationRecord>> = _documentVerifications.asStateFlow()

    private val _docVerifyBusy = MutableStateFlow(false)
    val docVerifyBusy: StateFlow<Boolean> = _docVerifyBusy.asStateFlow()

    private val _docVerifyOutcome = MutableStateFlow<com.example.enterprise.DocumentVerificationOutcome?>(null)
    val docVerifyOutcome: StateFlow<com.example.enterprise.DocumentVerificationOutcome?> = _docVerifyOutcome.asStateFlow()

    private val _pendingVerifyCodeFromLink = MutableStateFlow<String?>(null)
    val pendingVerifyCodeFromLink: StateFlow<String?> = _pendingVerifyCodeFromLink.asStateFlow()

    private val _stateSnapshots = MutableStateFlow<List<com.example.enterprise.StateSnapshotRecord>>(emptyList())
    val stateSnapshots: StateFlow<List<com.example.enterprise.StateSnapshotRecord>> = _stateSnapshots.asStateFlow()

    private val _lastSolverReport = MutableStateFlow<com.example.enterprise.SolverReport?>(null)
    val lastSolverReport: StateFlow<com.example.enterprise.SolverReport?> = _lastSolverReport.asStateFlow()

    private val connectivityMonitor = com.example.enterprise.ConnectivityAutoMonitor(application) { isOnline ->
        val wasOffline = _isOffline.value
        _isOffline.value = !isOnline
        if (isOnline && wasOffline) {
            autoReplayOfflineQueue()
        }
    }

    init {
        _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(null)
        connectivityMonitor.start()
        _isOffline.value = !connectivityMonitor.isCurrentlyOnline()
        viewModelScope.launch {
            // Land immediately on PublicSchoolScreen & warm UI from Room cache in <15ms
            _showOnboarding.value = false
            _onboardingInitialized.value = true

            launch(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val cachedCms = erpRepo.readCachedCmsOverrides()
                    if (cachedCms.isNotEmpty()) {
                        _cmsOverrides.value = cachedCms
                        _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(cachedCms["site.festival_theme"])
                    }
                    val cachedGallery = repo.readCachedEventGallery()
                    if (cachedGallery.isNotEmpty()) _publicGallery.value = cachedGallery
                    val cachedNotices = repo.readCachedPublicNotices()
                    if (cachedNotices.isNotEmpty()) _publicNotices.value = cachedNotices
                    val cachedPages = erpRepo.readCachedCustomPages()
                    if (cachedPages.isNotEmpty()) _customPages.value = cachedPages
                    val cachedDownloads = repo.readCachedImportantDownloads()
                    if (cachedDownloads.isNotEmpty()) _importantDownloads.value = cachedDownloads
                    _topperAlumni.value = repo.readCachedToppersAlumni()
                    _ptmSlots.value = repo.readCachedPtmSlots()
                    _libraryBooks.value = repo.readCachedLibraryBooks()
                    _libraryLoans.value = repo.readCachedLibraryLoans()
                    _certificates.value = repo.readCachedCertificates()
                    val cachedCrest = cachedCms["site.crest_logo"]?.takeIf { it.startsWith("http", true) }
                        ?: repo.readCachedCrestLogo()
                    if (!cachedCrest.isNullOrBlank()) _crestLogoUrl.value = cachedCrest
                    _queuedOperations.value = repo.getQueuedOperations()
                    _pendingMutationCount.value = _queuedOperations.value.size
                    _documentVerifications.value = repo.readCachedDocumentVerifications()
                    _stateSnapshots.value = repo.readCachedStateSnapshots()
                }
            }

            launch { refreshPublicWebsite() }

            val auth = sessionStore.currentAuth()
            if (auth.accessToken.isNotBlank() && auth.profile != null) {
                _currentProfile.value = auth.profile
                if (com.example.utils.AppReviewAuth.isReviewProfile(auth.profile)) {
                    hydrateReviewSandboxIfEmpty()
                }
                if (auth.profile.role == UserRole.DESIGNER) {
                    _designerPublicStudioMode.value = true
                    _designerToolbarOpen.value = true
                }
                val bioOn = sessionStore.biometricEnabled.first()
                _biometricLocked.value = bioOn
                launch(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching {
                        val cachedStu = repo.readCachedStudents()
                        if (cachedStu.isNotEmpty() && _students.value.isEmpty()) {
                            _students.value = AcademicLogic.sortStudentsNumerically(cachedStu)
                        }
                        val cachedProf = repo.readCachedProfiles()
                        if (cachedProf.isNotEmpty() && _profiles.value.isEmpty()) _profiles.value = cachedProf
                        val cachedAtt = repo.readCachedAttendance()
                        if (cachedAtt.isNotEmpty() && _attendance.value.isEmpty()) _attendance.value = cachedAtt
                        val cachedHw = repo.readCachedHomework()
                        if (cachedHw.isNotEmpty() && _homework.value.isEmpty()) _homework.value = cachedHw
                        val cachedNot = repo.readCachedNotices()
                        if (cachedNot.isNotEmpty() && _notices.value.isEmpty()) _notices.value = cachedNot
                        val cachedEv = repo.readCachedEvents()
                        if (cachedEv.isNotEmpty() && _events.value.isEmpty()) _events.value = cachedEv
                    }
                }
                syncPortalData(quiet = true)
            }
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
                coroutineScope {
                    launch {
                        runCatching {
                            val (gallery, isLive) = repo.fetchEventGalleryPublic()
                            _publicGallery.value = gallery
                            _isOffline.value = !isLive && !hasInternetConnection()
                        }
                    }
                    launch {
                        runCatching { _publicNotices.value = repo.fetchPublicNotices() }
                    }
                    val cmsDeferred = async { runCatching { erpRepo.fetchAllCmsOverrides() }.getOrElse { _cmsOverrides.value } }
                    val crestDeferred = async { runCatching { repo.fetchSiteCrestLogo() }.getOrNull() }
                    launch {
                        runCatching { _customPages.value = erpRepo.fetchCustomPages() }
                    }
                    launch {
                        runCatching { _importantDownloads.value = repo.fetchImportantDownloads() }
                    }
                    launch {
                        runCatching { _topperAlumni.value = repo.fetchToppersAlumni() }
                    }
                    val overrides = cmsDeferred.await()
                    _cmsOverrides.value = overrides
                    _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(overrides["site.festival_theme"])
                    val cmsLogo = overrides["site.crest_logo"]?.takeIf { it.startsWith("http", true) }
                    _crestLogoUrl.value = cmsLogo ?: crestDeferred.await() ?: _crestLogoUrl.value
                }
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
                _pendingMutationCount.value = repo.pendingOfflineCount()
                val msg = if (SupabaseConfig.isConfigured && !created.id.startsWith("loc-")) {
                    "Office team will contact $phone shortly."
                } else {
                    "Saved safely on device & queued for school office sync."
                }
                notifyUser("Admission Inquiry Submitted", msg)
            } catch (e: Exception) {
                notifyUser(
                    "Inquiry Saved Notice",
                    if (SupabaseConfig.isBackendKeyIssue(e)) "Saved locally. Configure SUPABASE_ANON_KEY in Cloud Sync Secrets for cloud sync." else (e.message ?: "Unable to submit inquiry."),
                    isError = true,
                )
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
                notifyUser(
                    "Verification Unavailable",
                    if (SupabaseConfig.isBackendKeyIssue(e)) "Live cloud verification requires SUPABASE_ANON_KEY in Cloud Sync Secrets." else (e.message ?: "Unable to verify."),
                    isError = true,
                )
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
                if (com.example.utils.AppReviewAuth.isReviewProfile(profile)) {
                    hydrateReviewSandboxIfEmpty()
                }
                if (profile.role == UserRole.DESIGNER) {
                    _designerPublicStudioMode.value = true
                    _designerToolbarOpen.value = true
                } else {
                    _designerPublicStudioMode.value = false
                }
                syncPortalData(quiet = true)
                onSuccess()
            } catch (e: Exception) {
                _loginError.value = if (SupabaseConfig.isBackendKeyIssue(e)) {
                    "Live cloud login needs SUPABASE_ANON_KEY in Cloud Sync Secrets. You can sign in right now using Demo Account: demo@sarswati.com / Demo@1234."
                } else {
                    e.message ?: "Sign in failed."
                }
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
            _designerPublicStudioMode.value = false
            _designerToolbarOpen.value = true
            _requestedPortalView.value = null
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
                    val flushSummary = runCatching { repo.flushOfflineQueueWithConflictCheck() }.getOrNull()
                    if (flushSummary != null) {
                        if (flushSummary.conflictsDetected.isNotEmpty()) {
                            _syncConflicts.value = flushSummary.conflictsDetected
                            _showOfflineQueueModal.value = true
                            notifyUser(
                                "Sync Conflict Detected",
                                "${flushSummary.conflictsDetected.size} local write(s) need Local vs Remote review.",
                                isError = true,
                            )
                        } else if (flushSummary.syncedCount > 0) {
                            notifyUser("Offline Changes Synced", "${flushSummary.syncedCount} queued updates pushed to Supabase.")
                        }
                    }
                }
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = _queuedOperations.value.size
                coroutineScope {
                    val stuJob = async {
                        val list = runCatching { AcademicLogic.sortStudentsNumerically(repo.fetchStudents()) }.getOrElse { _students.value }
                        _students.value = list
                        list
                    }
                    launch { runCatching { _profiles.value = repo.fetchProfiles() } }
                    launch { runCatching { _attendance.value = repo.fetchAttendance() } }
                    launch { runCatching { _homework.value = repo.fetchHomework() } }
                    launch { runCatching { _notices.value = repo.fetchNotices() } }
                    launch { runCatching { _marksRows.value = repo.fetchMarksForTerm(_selectedMarksTerm.value) } }
                    launch { runCatching { _syllabusTopics.value = repo.fetchSyllabusTopics() } }
                    launch { runCatching { _timetables.value = repo.fetchTimetableSlots() } }
                    launch { runCatching { _proxies.value = repo.fetchProxyAssignments() } }
                    launch { runCatching { _events.value = repo.fetchEvents() } }
                    val feeRecJob = async {
                        val list = runCatching { repo.fetchFeeRecords() }.getOrElse { _feeRecords.value }
                        _feeRecords.value = list
                        list
                    }
                    launch { runCatching { _feeStructures.value = repo.fetchClassFeeStructures(sessionYear) } }
                    launch { runCatching { _feeAccounts.value = repo.fetchStudentFeeAccounts(sessionYear) } }
                    launch { runCatching { _feeTransactions.value = repo.fetchFeeTransactions(sessionYear) } }
                    launch { runCatching { _leaves.value = repo.fetchLeaveApplications() } }
                    launch { runCatching { _transportRoutes.value = repo.fetchTransportRoutes() } }
                    val notifJob = async { runCatching { repo.fetchNotifications() }.getOrElse { _notifications.value } }
                    launch { runCatching { _academicSessions.value = repo.fetchAcademicSessions() } }
                    launch { runCatching { _savedPapers.value = repo.fetchSavedPapers() } }
                    launch {
                        if (profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER) {
                            runCatching { _inquiries.value = repo.fetchInquiries() }
                            runCatching { _archivedStudents.value = erpRepo.fetchArchivedStudents() }
                        } else {
                            _inquiries.value = emptyList()
                            _archivedStudents.value = emptyList()
                        }
                    }
                    launch { runCatching { _publicGallery.value = repo.fetchEventGalleryPublic().first } }
                    launch { runCatching { _seatingPlans.value = repo.fetchExamSeatingPlans() } }
                    launch { runCatching { _publishSettings.value = repo.fetchExamPublishSettings(sessionYear) } }
                    launch { runCatching { _termLedger.value = repo.fetchTermLedger(sessionYear) } }
                    launch { runCatching { _classExamSchemes.value = erpRepo.fetchClassExamSchemes(sessionYear) } }
                    launch { runCatching { _studentEvalMeta.value = erpRepo.fetchStudentEvaluationMeta(sessionYear) } }
                    launch { runCatching { _teacherAssignments.value = erpRepo.fetchTeacherSubjectAssignments() } }
                    launch { runCatching { _examAuditLogs.value = erpRepo.fetchExamAuditLogs() } }
                    val cmsJob = async {
                        val overrides = runCatching { erpRepo.fetchAllCmsOverrides(forceRefresh = true) }.getOrElse { _cmsOverrides.value }
                        _cmsOverrides.value = overrides
                        _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(overrides["site.festival_theme"])
                        overrides
                    }
                    launch { runCatching { _branches.value = erpRepo.loadBranches() } }
                    launch { runCatching { _salaryProfiles.value = erpRepo.loadSalaryProfiles() } }
                    launch { runCatching { _payrollLines.value = erpRepo.loadPayrollLines() } }
                    val voucherJob = async { runCatching { erpRepo.loadManualVouchers() }.getOrElse { emptyList() } }
                    launch { runCatching { _gatewayConfig.value = erpRepo.loadGatewayConfig() } }
                    launch { runCatching { _gatewayOrders.value = erpRepo.loadGatewayOrders() } }
                    launch { runCatching { _biometricDevices.value = erpRepo.loadBiometricDevices() } }
                    launch { runCatching { _identityBindings.value = erpRepo.loadIdentityBindings() } }
                    launch { runCatching { _biometricPunches.value = erpRepo.loadBiometricPunches() } }
                    launch { runCatching { _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs() } }
                    launch { runCatching { _customPages.value = erpRepo.fetchCustomPages() } }
                    launch { runCatching { _importantDownloads.value = repo.fetchImportantDownloads() } }
                    launch { runCatching { _topperAlumni.value = repo.fetchToppersAlumni() } }
                    launch { runCatching { _ptmSlots.value = repo.fetchPtmSlots() } }
                    launch { runCatching { _libraryBooks.value = repo.fetchLibraryBooks() } }
                    launch { runCatching { _libraryLoans.value = repo.fetchLibraryLoans() } }
                    launch { runCatching { _certificates.value = repo.fetchCertificates() } }
                    launch { runCatching { _documentVerifications.value = repo.fetchDocumentVerifications() } }
                    launch {
                        if (profile.role == UserRole.PRINCIPAL || profile.role == UserRole.DESIGNER) {
                            runCatching { _stateSnapshots.value = repo.fetchStateSnapshots() }
                        }
                    }
                    val crestJob = async { runCatching { repo.fetchSiteCrestLogo() }.getOrElse { _crestLogoUrl.value } }

                    launch {
                        val overrides = cmsJob.await()
                        val cmsLogo = overrides["site.crest_logo"]?.takeIf { it.startsWith("http", true) }
                        _crestLogoUrl.value = cmsLogo ?: crestJob.await()
                    }
                    launch {
                        val feeRecs = feeRecJob.await()
                        val manualVouchers = voucherJob.await()
                        val manualRefs = manualVouchers.map { it.referenceNo }.toSet()
                        val feeAutoVouchers = feeRecs.filter { it.paidAmount > 0 && it.receiptNo !in manualRefs }.map { f ->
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
                    }
                    launch {
                        val latestStudents = stuJob.await()
                        val linked = AcademicLogic.findLinkedStudent(latestStudents, profile)
                        val targeted = notifJob.await().filter {
                            AcademicLogic.isNotificationTargetedToUser(it, profile, linked)
                        }
                        _notifications.value = targeted
                        dispatchNewSystemAlerts(targeted)
                    }
                }

                if (com.example.utils.AppReviewAuth.isReviewProfile(profile)) {
                    hydrateReviewSandboxIfEmpty()
                }
                _pendingMutationCount.value = repo.pendingOfflineCount()
                val timeStr = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
                _lastSyncLabel.value = when {
                    com.example.utils.AppReviewAuth.isReviewProfile(profile) && !SupabaseConfig.isConfigured -> "Review Mode Ready"
                    online -> "Synced $timeStr"
                    else -> "Offline Cache"
                }
                if (online) sessionStore.updateLastSync(System.currentTimeMillis())
                if (!quiet) notifyUser("Cloud Sync Complete", if (online) "All tables refreshed from Supabase." else "Showing offline Room cache.")
            } catch (e: Exception) {
                if (com.example.utils.AppReviewAuth.isReviewProfile(profile)) {
                    hydrateReviewSandboxIfEmpty()
                    _lastSyncLabel.value = "Review Mode Ready"
                }
                if (!quiet) notifyUser("Sync Notice", e.message ?: "Using offline cache.", isError = true)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private fun hydrateReviewSandboxIfEmpty() {
        if (_profiles.value.isEmpty()) _profiles.value = com.example.utils.AppReviewAuth.sampleProfiles()
        if (_students.value.isEmpty()) _students.value = AcademicLogic.sortStudentsNumerically(com.example.utils.AppReviewAuth.sampleStudents())
        if (_attendance.value.isEmpty()) _attendance.value = com.example.utils.AppReviewAuth.sampleAttendance()
        if (_homework.value.isEmpty()) _homework.value = com.example.utils.AppReviewAuth.sampleHomework()
        if (_notices.value.isEmpty()) _notices.value = com.example.utils.AppReviewAuth.sampleNotices()
        if (_marksRows.value.isEmpty()) _marksRows.value = com.example.utils.AppReviewAuth.sampleMarks()
        if (_syllabusTopics.value.isEmpty()) _syllabusTopics.value = com.example.utils.AppReviewAuth.sampleSyllabus()
        if (_timetables.value.isEmpty()) _timetables.value = com.example.utils.AppReviewAuth.sampleTimetables()
        if (_events.value.isEmpty()) _events.value = com.example.utils.AppReviewAuth.sampleEvents()
        if (_feeRecords.value.isEmpty()) _feeRecords.value = com.example.utils.AppReviewAuth.sampleFees()
        if (_transportRoutes.value.isEmpty()) _transportRoutes.value = com.example.utils.AppReviewAuth.sampleTransportRoutes()
        if (_leaves.value.isEmpty()) _leaves.value = com.example.utils.AppReviewAuth.sampleLeaves()
        if (_notifications.value.isEmpty()) _notifications.value = com.example.utils.AppReviewAuth.sampleNotifications()
        if (_academicSessions.value.isEmpty()) _academicSessions.value = com.example.utils.AppReviewAuth.sampleSessions()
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
                if (com.example.utils.AppReviewAuth.isReviewProfile(_currentProfile.value)) {
                    val existing = _attendance.value.filterNot { it.attendanceDate == dateStr && it.className == className && it.section == section }
                    _attendance.value = rows + existing
                    notifyUser("Attendance Saved (Review Mode)", "${rows.size} student(s) updated for $className-$section ($dateStr).")
                } else {
                    notifyUser("Save Failed", e.message ?: "Unable to save attendance.", isError = true)
                }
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
                if (com.example.utils.AppReviewAuth.isReviewProfile(_currentProfile.value)) {
                    val today = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
                    val item = HomeworkItem(
                        id = "rev-hw-${System.currentTimeMillis()}",
                        title = title.trim(),
                        description = description.trim(),
                        className = className,
                        section = section,
                        subject = subject,
                        teacherName = teacherName,
                        assignedDate = today,
                        dueDate = dueDate.trim(),
                    )
                    _homework.value = listOf(item) + _homework.value
                    notifyUser("Homework Assigned (Review Mode)", "$subject · $className-$section")
                } else {
                    notifyUser("Failed to Assign Homework", e.message ?: "Error saving homework.", isError = true)
                }
            }
        }
    }

    fun deleteHomework(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteHomework(id); syncPortalData(quiet = true) }
                .onFailure {
                    if (com.example.utils.AppReviewAuth.isReviewProfile(_currentProfile.value)) {
                        _homework.value = _homework.value.filterNot { it.id == id }
                    } else {
                        notifyUser("Delete Failed", it.message ?: "", isError = true)
                    }
                }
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
                if (com.example.utils.AppReviewAuth.isReviewProfile(_currentProfile.value)) {
                    val today = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(Date())
                    val item = NoticeItem("rev-not-${System.currentTimeMillis()}", title.trim(), audience, today, priority, issuedBy)
                    _notices.value = listOf(item) + _notices.value
                    notifyUser("Notice Broadcasted (Review Mode)", title)
                } else {
                    notifyUser("Notice Failed", e.message ?: "", isError = true)
                }
            }
        }
    }

    fun deleteNotice(id: String) {
        viewModelScope.launch {
            runCatching { repo.deleteNotice(id); syncPortalData(quiet = true) }
                .onFailure {
                    if (com.example.utils.AppReviewAuth.isReviewProfile(_currentProfile.value)) {
                        _notices.value = _notices.value.filterNot { it.id == id }
                    }
                }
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
                if (com.example.utils.AppReviewAuth.isReviewProfile(_currentProfile.value)) {
                    val newStu = StudentRecord(
                        id = "rev-stu-${System.currentTimeMillis()}",
                        admissionNo = admissionNo.ifBlank { "SSVM-${System.currentTimeMillis() % 10000}" },
                        rollNo = rollNo.trim(),
                        name = name.trim(),
                        className = className,
                        section = section,
                        guardianName = guardianName.trim(),
                        mobile = mobile.trim(),
                        house = house,
                        address = address.trim(),
                        fatherName = guardianName.trim(),
                        academicSession = activeSession.value,
                    )
                    _students.value = AcademicLogic.sortStudentsNumerically(_students.value + newStu)
                    notifyUser("Student Enrolled (Review Mode)", "$name ($className-$section) added.")
                } else {
                    notifyUser("Enroll Failed", e.message ?: "", isError = true)
                }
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
        val actor = _currentProfile.value
        val existingForScope = _marksRows.value.filter { it.subject.equals(subject, true) && it.examTerm == term }
        val beforeJson = serializeMarksEntryRowsJson(existingForScope)
        val afterJson = serializeMarksEntryRowsJson(rows)
        viewModelScope.launch {
            try {
                if (actor != null) {
                    val snap = com.example.enterprise.SnapshotRollbackEngine.createSnapshot(
                        operationType = com.example.enterprise.BulkSnapshotType.MARKS_BATCH_SAVE,
                        targetTable = "exam_marks",
                        summaryLabel = "$subject ($term) · ${rows.size} student(s)",
                        actorName = actor.userName,
                        actorEmail = actor.email,
                        actorRole = actor.role.wireValue,
                        affectedCount = rows.size,
                        beforeStateJson = beforeJson,
                        afterStateJson = afterJson,
                    )
                    _stateSnapshots.value = repo.saveStateSnapshot(snap)
                }
                val synced = repo.upsertExamMarks(rows, subject, term)
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = _queuedOperations.value.size
                // Update optimistic local list immediately for smooth offline UX
                val updatedIds = rows.map { it.studentId }.toSet()
                val preserved = _marksRows.value.filterNot {
                    it.subject.equals(subject, true) && it.examTerm == term && it.studentId in updatedIds
                }
                _marksRows.value = preserved + rows
                if (synced) syncPortalData(quiet = true)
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
        val actor = _currentProfile.value
        val collector = actor?.userName ?: "Principal"
        val beforeFeesJson = serializeFeeTransactionsJson(_feeTransactions.value.filter { it.studentId == student.id })
        viewModelScope.launch {
            try {
                val tx = repo.collectFeePayment(student, sessionYear, months, amount, mode, remarks, collector)
                _feeTransactions.value = listOf(tx) + _feeTransactions.value
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = _queuedOperations.value.size
                if (actor != null) {
                    val afterFeesJson = serializeFeeTransactionsJson(listOf(tx) + _feeTransactions.value.filter { it.studentId == student.id })
                    val snap = com.example.enterprise.SnapshotRollbackEngine.createSnapshot(
                        operationType = com.example.enterprise.BulkSnapshotType.FEE_SYNC,
                        targetTable = "fee_transactions",
                        summaryLabel = "Fee Receipt ${tx.receiptNo} (${student.name} · ₹$amount)",
                        actorName = actor.userName,
                        actorEmail = actor.email,
                        actorRole = actor.role.wireValue,
                        affectedCount = 1,
                        beforeStateJson = beforeFeesJson,
                        afterStateJson = afterFeesJson,
                    )
                    _stateSnapshots.value = repo.saveStateSnapshot(snap)
                }
                val verRecord = com.example.enterprise.DocumentIntegrityEngine.sealFeeReceipt(tx)
                repo.saveDocumentVerification(verRecord, collector)
                _documentVerifications.value = listOf(verRecord) + _documentVerifications.value.filterNot { it.verificationCode == verRecord.verificationCode }
                syncPortalData(quiet = true)
                notifyUser("Fee Collected (${tx.receiptNo})", "${AcademicLogic.formatInr(amount)} sealed (${verRecord.verificationCode})")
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

    fun sendHelpDeskMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        val now = SimpleDateFormat("hh:mm a", Locale.ENGLISH).format(Date())
        val userMsg = ChatMessage(id = "u-${System.currentTimeMillis()}", sender = "user", text = trimmed, timestamp = now)
        val replyText = SmartHelpDeskEngine.answerQuery(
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
        _helpDeskMessages.value = _helpDeskMessages.value + userMsg + botMsg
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
        val prevOverrides = _cmsOverrides.value
        val prevFestival = _activeFestival.value
        val prevCrest = _crestLogoUrl.value

        // Immediate 0ms optimistic UI & theme switch
        val next = prevOverrides.toMutableMap().apply { put(key, value) }
        _cmsOverrides.value = next
        if (key == "site.crest_logo" && value.startsWith("http", true)) _crestLogoUrl.value = value
        if (key == "site.festival_theme") _activeFestival.value = FestivalThemeEngine.resolveActiveFestival(value)

        viewModelScope.launch {
            try {
                erpRepo.upsertCmsOverride(key, value, type, actor)
                notifyUser(
                    if (key == "site.festival_theme") "Festival Theme Applied" else "CMS Saved",
                    if (key == "site.festival_theme") (_activeFestival.value?.festival?.label ?: "Standard Theme") else "$key updated live.",
                )
            } catch (e: Exception) {
                _cmsOverrides.value = prevOverrides
                _activeFestival.value = prevFestival
                _crestLogoUrl.value = prevCrest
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
    // DESIGNER STUDIO ROUTING & NO-CODE CUSTOM PAGES
    // =========================================================================
    fun toggleDesignerToolbar() {
        _designerToolbarOpen.value = !_designerToolbarOpen.value
    }

    fun enterDesignerPublicStudio(openToolbar: Boolean = true) {
        _designerPublicStudioMode.value = true
        _designerToolbarOpen.value = openToolbar
    }

    fun exitDesignerPublicStudioToPortal(targetView: NavView = NavView.DASHBOARD) {
        _requestedPortalView.value = targetView
        _designerPublicStudioMode.value = false
    }

    fun consumeRequestedPortalView() {
        _requestedPortalView.value = null
    }

    fun saveCustomPage(page: CustomPageRecord) {
        val actor = _currentProfile.value ?: return
        if (page.title.trim().isBlank()) {
            notifyUser("Title Required", "Please provide a page title.", isError = true)
            return
        }
        viewModelScope.launch {
            try {
                _customPages.value = erpRepo.upsertCustomPage(page, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Page Saved", "#page/${com.example.utils.CustomPagesLogic.sanitizeSlug(page.slug.ifBlank { page.title })} updated live.")
            } catch (e: Exception) {
                notifyUser("Save Page Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun deleteCustomPage(pageId: String) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            try {
                _customPages.value = erpRepo.deleteCustomPage(pageId, actor)
                _securityAuditLogs.value = erpRepo.loadEnterpriseAuditLogs()
                notifyUser("Page Deleted", "Removed custom page from public navbar & routes.")
            } catch (e: Exception) {
                notifyUser("Delete Failed", e.message ?: "", isError = true)
            }
        }
    }

    fun uploadCustomPageMedia(fileName: String, bytes: ByteArray, mime: String, onUploaded: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val url = erpRepo.uploadCustomPageMedia(fileName, bytes, mime)
                notifyUser("Image Uploaded", "Inserted media URL from Supabase Storage.")
                onUploaded(url)
            } catch (e: Exception) {
                notifyUser("Upload Failed", e.message ?: "", isError = true)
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
        val existingScope = _termLedger.value.filter { it.className == className && it.examTerm == term && it.subjectName.equals(subjectName, true) }
        val beforeJson = serializeTermLedgerJson(existingScope)
        val afterJson = serializeTermLedgerJson(rows)
        viewModelScope.launch {
            try {
                val snap = com.example.enterprise.SnapshotRollbackEngine.createSnapshot(
                    operationType = com.example.enterprise.BulkSnapshotType.TERM_LEDGER_BATCH,
                    targetTable = "student_exam_ledger",
                    summaryLabel = "Ledger $className · $subjectName ($term · ${rows.size} rows)",
                    actorName = actor.userName,
                    actorEmail = actor.email,
                    actorRole = actor.role.wireValue,
                    affectedCount = rows.size,
                    beforeStateJson = beforeJson,
                    afterStateJson = afterJson,
                )
                _stateSnapshots.value = repo.saveStateSnapshot(snap)
                val synced = erpRepo.upsertTermLedgerRows(rows, actor.userName)
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = _queuedOperations.value.size
                erpRepo.appendExamAuditLog(actor.userName, actor.role.wireValue, "Saved $subjectName marks ($term) for ${rows.size} students", className)
                if (synced) syncPortalData(quiet = true)
                notifyUser(if (synced) "Ledger Saved" else "Ledger Queued Offline", "$subjectName ($term) ${if (synced) "synced to Supabase." else "queued safely offline."}")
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

    // =========================================================================
    // IMPORTANT DOWNLOADS (PUBLIC READ/DOWNLOAD + PRINCIPAL/DESIGNER UPLOAD)
    // =========================================================================
    fun publishImportantDownload(
        title: String,
        category: String,
        description: String,
        targetClass: String,
        pickedUri: android.net.Uri?,
        onDone: () -> Unit = {},
    ) {
        val actor = _currentProfile.value
        if (actor == null || !com.example.utils.ImportantDownloadsEngine.canManageDownloads(actor.role)) {
            notifyUser("Restricted Action", "Only Admin (Principal) or Designer can upload documents.", isError = true)
            return
        }
        if (pickedUri == null) {
            notifyUser("Choose a File", "Select a PDF, Doc, Sheet, or Image file first.", isError = true)
            return
        }
        viewModelScope.launch {
            _downloadUploadBusy.value = true
            try {
                val appContext = getApplication<Application>()
                val picked = com.example.utils.DocumentFileHelper.readPickedDocument(appContext, pickedUri)
                val check = com.example.utils.ImportantDownloadsEngine.validateDownloadUpload(
                    title = title,
                    category = category,
                    fileName = picked.fileName,
                    mimeType = picked.mimeType,
                    sizeBytes = picked.bytes.size.toLong(),
                )
                if (!check.isValid) {
                    notifyUser("Invalid Document", check.error ?: "Check file details.", isError = true)
                    return@launch
                }
                val savedFile = com.example.utils.DocumentFileHelper.saveBytesToDocuments(
                    context = appContext,
                    fileName = "${System.currentTimeMillis()}_${check.normalizedFileName}",
                    bytes = picked.bytes,
                )
                val (updated, syncedRemote) = repo.publishImportantDownload(
                    actor = actor,
                    title = title,
                    category = category,
                    description = description,
                    targetClass = targetClass,
                    fileName = check.normalizedFileName,
                    mimeType = check.resolvedMimeType,
                    bytes = picked.bytes,
                    localFilePath = savedFile.absolutePath,
                )
                _importantDownloads.value = updated
                notifyUser(
                    if (syncedRemote) "Document Published Live" else "Document Saved Locally",
                    if (syncedRemote) "${title.trim()} is now live for all students & visitors."
                    else "${title.trim()} saved on device. Add SUPABASE_ANON_KEY in Cloud Sync Secrets for cloud sync.",
                )
                onDone()
            } catch (e: Exception) {
                notifyUser("Upload Failed", e.message ?: "Could not publish file.", isError = true)
            } finally {
                _downloadUploadBusy.value = false
            }
        }
    }

    fun deleteImportantDownload(record: ImportantDownloadRecord) {
        val actor = _currentProfile.value
        if (actor == null || !com.example.utils.ImportantDownloadsEngine.canManageDownloads(actor.role)) {
            notifyUser("Restricted Action", "Only Admin (Principal) or Designer can delete documents.", isError = true)
            return
        }
        viewModelScope.launch {
            try {
                _importantDownloads.value = repo.deleteImportantDownload(actor, record)
                notifyUser("Document Removed", record.title)
            } catch (e: Exception) {
                notifyUser("Delete Failed", e.message ?: "Could not delete file.", isError = true)
            }
        }
    }

    fun openOrDownloadDocument(record: ImportantDownloadRecord) {
        viewModelScope.launch {
            _busyDownloadId.value = record.id
            try {
                val appContext = getApplication<Application>()
                val file = resolveLocalDocumentFile(appContext, record)
                val opened = com.example.utils.DocumentFileHelper.openFile(appContext, file, record.mimeType)
                if (!opened) {
                    notifyUser("File Saved", "Saved ${file.name} in app documents.")
                }
            } catch (e: Exception) {
                notifyUser("Download Failed", e.message ?: "Unable to open document.", isError = true)
            } finally {
                _busyDownloadId.value = null
            }
        }
    }

    fun shareImportantDownload(record: ImportantDownloadRecord) {
        viewModelScope.launch {
            _busyDownloadId.value = record.id
            try {
                val appContext = getApplication<Application>()
                val file = resolveLocalDocumentFile(appContext, record)
                val shared = com.example.utils.DocumentFileHelper.shareFile(
                    context = appContext,
                    file = file,
                    mimeType = record.mimeType,
                    title = record.title,
                )
                if (!shared) {
                    notifyUser("Share Unavailable", "No compatible share app found on device.", isError = true)
                }
            } catch (e: Exception) {
                notifyUser("Share Failed", e.message ?: "Unable to share document.", isError = true)
            } finally {
                _busyDownloadId.value = null
            }
        }
    }

    private suspend fun resolveLocalDocumentFile(
        context: Context,
        record: ImportantDownloadRecord,
    ): java.io.File {
        record.localFilePath?.let { path ->
            val f = java.io.File(path)
            if (f.exists() && f.length() > 0L) return f
        }
        val docsDir = java.io.File(context.filesDir, "documents").apply { if (!exists()) mkdirs() }
        val safeName = com.example.utils.ImportantDownloadsEngine.sanitizeFileName(record.fileName)
        val cachedByName = java.io.File(docsDir, safeName)
        if (cachedByName.exists() && cachedByName.length() > 0L) return cachedByName

        val remoteBytes = repo.downloadRemoteDocumentBytes(record)
        val bytesToSave = remoteBytes ?: com.example.utils.ImportantDownloadsEngine.buildStarterPdfBytes(record)
        val saved = com.example.utils.DocumentFileHelper.saveBytesToDocuments(
            context = context,
            fileName = safeName,
            bytes = bytesToSave,
        )
        _importantDownloads.value = _importantDownloads.value.map {
            if (it.id == record.id) it.copy(localFilePath = saved.absolutePath, fileSizeBytes = saved.length()) else it
        }
        return saved
    }

    private fun hasInternetConnection(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    // =========================================================================
    // TOPPERS & ALUMNI, PTM BOOKING, SMART LIBRARY, CERTIFICATES HUB ACTIONS
    // =========================================================================
    fun saveTopperAlumni(
        studentName: String,
        category: String,
        classOrBatch: String,
        scoreOrAchievement: String,
        quote: String,
        house: String,
    ) {
        val actor = _currentProfile.value ?: return
        val err = com.example.utils.CampusExtensionsEngine.validateTopperInput(studentName, classOrBatch, scoreOrAchievement)
        if (err != null) {
            notifyUser("Check Entry", err, isError = true)
            return
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val record = TopperAlumniRecord(
            id = "top-${System.currentTimeMillis()}",
            studentName = studentName.trim(),
            category = category,
            classOrBatch = classOrBatch.trim(),
            scoreOrAchievement = scoreOrAchievement.trim(),
            quote = quote.trim(),
            house = house,
            isFeatured = true,
            createdAt = today,
        )
        val next = listOf(record) + _topperAlumni.value
        _topperAlumni.value = next
        viewModelScope.launch {
            repo.saveToppersAlumni(next, actor.userName)
            notifyUser("Added to Wall of Fame", "${record.studentName} published.")
        }
    }

    fun deleteTopperAlumni(id: String) {
        val actor = _currentProfile.value ?: return
        val next = _topperAlumni.value.filterNot { it.id == id }
        _topperAlumni.value = next
        viewModelScope.launch {
            repo.saveToppersAlumni(next, actor.userName)
            notifyUser("Entry Removed", "Updated Topper & Alumni Wall.")
        }
    }

    fun createPtmSlot(ptmDate: String, timeSlot: String, className: String, teacherName: String) {
        val actor = _currentProfile.value ?: return
        if (ptmDate.isBlank() || timeSlot.isBlank() || teacherName.isBlank()) {
            notifyUser("Missing Details", "Enter date, time slot, and teacher name.", isError = true)
            return
        }
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val newSlot = PtmSlotRecord(
            id = "ptm-${System.currentTimeMillis()}",
            ptmDate = ptmDate.trim(),
            timeSlot = timeSlot.trim(),
            className = className.trim(),
            teacherName = teacherName.trim(),
            teacherEmail = actor.email,
            status = "Available",
            createdAt = today,
        )
        val next = listOf(newSlot) + _ptmSlots.value
        _ptmSlots.value = next
        viewModelScope.launch {
            repo.savePtmSlots(next, actor.userName)
            notifyUser("PTM Slot Published", "${newSlot.className} · ${newSlot.timeSlot}")
        }
    }

    fun bookPtmSlot(slotId: String, studentName: String, parentName: String, topic: String) {
        val actor = _currentProfile.value ?: return
        val res = com.example.utils.CampusExtensionsEngine.bookPtmSlot(
            slots = _ptmSlots.value,
            slotId = slotId,
            studentName = studentName,
            parentName = parentName,
            studentEmail = actor.email,
            topic = topic,
        )
        res.onSuccess { updated ->
            _ptmSlots.value = updated
            val booked = updated.firstOrNull { it.id == slotId }
            viewModelScope.launch {
                repo.savePtmSlots(updated, actor.userName)
                notifyUser("PTM Slot Confirmed", "Token ${booked?.tokenCode ?: ""} · ${booked?.timeSlot ?: ""}")
            }
        }.onFailure { err ->
            notifyUser("Booking Failed", err.message ?: "Unable to book slot.", isError = true)
        }
    }

    fun cancelPtmSlot(slotId: String) {
        val actor = _currentProfile.value ?: return
        val next = com.example.utils.CampusExtensionsEngine.cancelPtmSlot(_ptmSlots.value, slotId)
        _ptmSlots.value = next
        viewModelScope.launch {
            repo.savePtmSlots(next, actor.userName)
            notifyUser("PTM Slot Released", "Slot is available again.")
        }
    }

    fun completePtmSlot(slotId: String, teacherNotes: String) {
        val actor = _currentProfile.value ?: return
        val next = com.example.utils.CampusExtensionsEngine.completePtmSlot(_ptmSlots.value, slotId, teacherNotes)
        _ptmSlots.value = next
        viewModelScope.launch {
            repo.savePtmSlots(next, actor.userName)
            notifyUser("PTM Meeting Completed", "Parent feedback note saved.")
        }
    }

    fun addLibraryBook(
        accessionNo: String,
        title: String,
        author: String,
        category: String,
        shelfCode: String,
        totalCopies: Int,
    ) {
        val actor = _currentProfile.value ?: return
        if (title.isBlank() || author.isBlank()) {
            notifyUser("Book Details Required", "Enter book title and author.", isError = true)
            return
        }
        val copies = totalCopies.coerceIn(1, 500)
        val book = LibraryBookRecord(
            id = "lib-${System.currentTimeMillis()}",
            accessionNo = accessionNo.trim().ifBlank { "LIB-${(1010..9999).random()}" },
            title = title.trim(),
            author = author.trim(),
            category = category,
            shelfCode = shelfCode.trim().ifBlank { "Rack A-1" },
            totalCopies = copies,
            availableCopies = copies,
        )
        val next = listOf(book) + _libraryBooks.value
        _libraryBooks.value = next
        viewModelScope.launch {
            repo.saveLibraryBooks(next, actor.userName)
            notifyUser("Book Added to Catalog", "${book.title} ($copies copies)")
        }
    }

    fun issueLibraryBook(bookId: String, student: StudentRecord, remarks: String) {
        val actor = _currentProfile.value ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val res = com.example.utils.CampusExtensionsEngine.issueBook(
            books = _libraryBooks.value,
            loans = _libraryLoans.value,
            bookId = bookId,
            student = student,
            issuedDate = today,
            remarks = remarks,
        )
        res.onSuccess { (nextBooks, nextLoans) ->
            _libraryBooks.value = nextBooks
            _libraryLoans.value = nextLoans
            viewModelScope.launch {
                repo.saveLibraryBooks(nextBooks, actor.userName)
                repo.saveLibraryLoans(nextLoans, actor.userName)
                notifyUser("Book Issued", "Issued to ${student.name} (14-day return due).")
            }
        }.onFailure { err ->
            notifyUser("Cannot Issue Book", err.message ?: "Issue failed.", isError = true)
        }
    }

    fun returnLibraryBook(loanId: String) {
        val actor = _currentProfile.value ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val res = com.example.utils.CampusExtensionsEngine.returnBook(
            books = _libraryBooks.value,
            loans = _libraryLoans.value,
            loanId = loanId,
            returnedDate = today,
        )
        res.onSuccess { (nextBooks, nextLoans) ->
            _libraryBooks.value = nextBooks
            _libraryLoans.value = nextLoans
            viewModelScope.launch {
                repo.saveLibraryBooks(nextBooks, actor.userName)
                repo.saveLibraryLoans(nextLoans, actor.userName)
                notifyUser("Book Returned", "Library stock updated.")
            }
        }.onFailure { err ->
            notifyUser("Return Failed", err.message ?: "Unable to mark return.", isError = true)
        }
    }

    fun issueOrRequestCertificate(
        student: StudentRecord,
        certificateType: String,
        purpose: String,
    ) {
        val actor = _currentProfile.value ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val isStaff = actor.role == UserRole.PRINCIPAL || actor.role == UserRole.TEACHER || actor.role == UserRole.DESIGNER
        val serial = com.example.utils.CampusExtensionsEngine.generateCertificateSerial(_certificates.value.size)
        val record = CertificateIssueRecord(
            id = "cert-${System.currentTimeMillis()}",
            serialNumber = serial,
            certificateType = certificateType,
            studentId = student.id,
            studentName = student.name,
            admissionNo = student.admissionNo,
            rollNo = student.rollNo,
            className = "${student.className}-${student.section}",
            fatherOrGuardianName = student.fatherName.ifBlank { student.guardianName },
            sessionYear = activeSession.value,
            purpose = purpose.trim().ifBlank { "Academic & Scholarship Verification" },
            status = if (isStaff) "Issued" else "Requested",
            issuedBy = if (isStaff) "${actor.userName} (${actor.shortLabel})" else "Pending Principal Approval",
            issuedDate = today,
        )
        val next = listOf(record) + _certificates.value
        _certificates.value = next
        viewModelScope.launch {
            repo.saveCertificates(next, actor.userName)
            notifyUser(
                if (isStaff) "Certificate Issued" else "Certificate Request Sent",
                "${record.certificateType} · ${record.serialNumber}",
            )
        }
    }

    fun approveCertificateRequest(certId: String) {
        val actor = _currentProfile.value ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val next = _certificates.value.map {
            if (it.id == certId) {
                it.copy(
                    status = "Issued",
                    issuedBy = "${actor.userName} (${actor.shortLabel})",
                    issuedDate = today,
                )
            } else it
        }
        _certificates.value = next
        viewModelScope.launch {
            repo.saveCertificates(next, actor.userName)
            notifyUser("Certificate Approved & Issued", "Ready for PDF download.")
        }
    }

    fun openOrShareCertificatePdf(record: CertificateIssueRecord, share: Boolean = false) {
        viewModelScope.launch {
            _busyCertificateId.value = record.id
            try {
                val appContext = getApplication<Application>()
                val pdfBytes = com.example.utils.CampusExtensionsEngine.buildCertificatePdfBytes(record)
                val fileName = "${record.serialNumber}_${record.studentName.replace(" ", "_")}.pdf"
                val savedFile = com.example.utils.DocumentFileHelper.saveBytesToDocuments(
                    context = appContext,
                    fileName = fileName,
                    bytes = pdfBytes,
                )
                if (share) {
                    val shared = com.example.utils.DocumentFileHelper.shareFile(
                        context = appContext,
                        file = savedFile,
                        mimeType = "application/pdf",
                        title = "${record.certificateType} (${record.serialNumber})",
                    )
                    if (!shared) notifyUser("Share Unavailable", "No compatible share app found.", isError = true)
                } else {
                    val opened = com.example.utils.DocumentFileHelper.openFile(
                        context = appContext,
                        file = savedFile,
                        mimeType = "application/pdf",
                    )
                    if (!opened) notifyUser("Certificate PDF Saved", "Saved ${savedFile.name} in Documents.")
                }
            } catch (e: Exception) {
                notifyUser("Certificate Export Failed", e.message ?: "Unable to export PDF.", isError = true)
            } finally {
                _busyCertificateId.value = null
            }
        }
    }

    // =========================================================================
    // ENTERPRISE CORE ENGINE ACTIONS (SYNC QUEUE, SOLVER, INTEGRITY, OMR, ROLLBACK)
    // =========================================================================
    override fun onCleared() {
        connectivityMonitor.stop()
        super.onCleared()
    }

    fun setOfflineQueueModalVisible(visible: Boolean) {
        _showOfflineQueueModal.value = visible
        if (visible) {
            viewModelScope.launch {
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = _queuedOperations.value.size
            }
        }
    }

    fun autoReplayOfflineQueue(showNotification: Boolean = true) {
        viewModelScope.launch {
            if (!connectivityMonitor.isCurrentlyOnline()) return@launch
            _isSyncing.value = true
            try {
                val summary = repo.flushOfflineQueueWithConflictCheck()
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = summary.remainingCount
                if (summary.conflictsDetected.isNotEmpty()) {
                    _syncConflicts.value = summary.conflictsDetected
                    _showOfflineQueueModal.value = true
                    if (showNotification) {
                        notifyUser(
                            "Sync Conflict Review Required",
                            "${summary.conflictsDetected.size} remote row(s) had newer updates.",
                            isError = true,
                        )
                    }
                } else if (summary.syncedCount > 0) {
                    if (showNotification) {
                        notifyUser("Auto-Replay Complete", "${summary.syncedCount} offline write(s) synced.")
                    }
                    if (_currentProfile.value != null) syncPortalData(quiet = true)
                }
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun resolveSyncConflict(
        conflict: com.example.enterprise.SyncConflictRecord,
        choice: com.example.enterprise.ConflictResolutionChoice,
    ) {
        viewModelScope.launch {
            try {
                repo.resolveOfflineConflict(conflict, choice)
                _syncConflicts.value = _syncConflicts.value.filterNot { it.operationId == conflict.operationId }
                _queuedOperations.value = repo.getQueuedOperations()
                _pendingMutationCount.value = _queuedOperations.value.size
                notifyUser(
                    "Conflict Resolved",
                    if (choice == com.example.enterprise.ConflictResolutionChoice.KEEP_LOCAL) {
                        "Local edit pushed over remote row."
                    } else {
                        "Remote server version preserved."
                    },
                )
                if (_currentProfile.value != null) syncPortalData(quiet = true)
            } catch (e: Exception) {
                notifyUser("Resolution Failed", e.message ?: "Unable to resolve conflict.", isError = true)
            }
        }
    }

    fun runAutoTimetableSolver(
        selectedClasses: List<String> = com.example.enterprise.TimetableSolverEngine.SOLVER_CLASSES,
        periodsPerDay: Int = 6,
    ) {
        val actor = _currentProfile.value ?: return
        viewModelScope.launch {
            _isSyncing.value = true
            try {
                val roster = com.example.enterprise.TimetableSolverEngine.defaultFacultyRoster(_profiles.value)
                val report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    com.example.enterprise.TimetableSolverEngine.solveTimetable(
                        classes = selectedClasses,
                        periodsPerDay = periodsPerDay,
                        teachers = roster,
                    )
                }
                _lastSolverReport.value = report
                // Merge solved classes with any untouched classes
                val untouched = _timetables.value.filterNot { it.className in selectedClasses }
                val combined = report.slots + untouched
                _timetables.value = combined
                repo.replaceTimetableSlots(report.slots)
                notifyUser(
                    "Auto-Solved ${report.totalClassesSolved} Classes",
                    "${report.totalSlotsPlaced} periods · ${report.morningCorePct}% morning core · ${report.hardViolations} conflicts",
                )
            } catch (e: Exception) {
                notifyUser("Solver Error", e.message ?: "Unable to solve timetable.", isError = true)
            } finally {
                _isSyncing.value = false
            }
        }
    }

    fun autoRebalanceProxyForAbsentTeacher(
        absentTeacherName: String,
        dayOfWeek: String,
        proxyDate: String,
    ): com.example.enterprise.ProxyRebalancePlan {
        val roster = com.example.enterprise.TimetableSolverEngine.defaultFacultyRoster(_profiles.value)
        val plan = com.example.enterprise.TimetableSolverEngine.rebalanceProxyForAbsentTeacher(
            absentTeacherName = absentTeacherName,
            dayOfWeek = dayOfWeek,
            proxyDate = proxyDate,
            allSlots = _timetables.value,
            teachers = roster,
        )
        if (plan.assignments.isNotEmpty()) {
            _proxies.value = plan.assignments + _proxies.value
            viewModelScope.launch {
                plan.assignments.forEach { px ->
                    runCatching {
                        repo.createProxyAssignment(
                            proxyDate = px.proxyDate,
                            className = px.className,
                            periodNumber = px.periodNumber,
                            subject = px.subject,
                            absentTeacher = px.absentTeacherName,
                            substituteTeacher = px.substituteTeacherName,
                        )
                    }
                }
                notifyUser(
                    "Auto-Rebalance Complete",
                    "${plan.assignments.size} proxy period(s) assigned for $absentTeacherName.",
                )
            }
        } else {
            notifyUser("No Periods Found", "No scheduled periods matched $absentTeacherName on $dayOfWeek.", isError = true)
        }
        return plan
    }

    fun sealReportCardVerification(
        student: StudentRecord,
        marks: List<MarksEntryRow>,
        examTerm: String,
    ): com.example.enterprise.DocumentVerificationRecord {
        val sessionYear = activeSession.value.removePrefix("Session ").trim().ifBlank { "2026-27" }
        val actorName = _currentProfile.value?.userName ?: "Principal"
        val rec = com.example.enterprise.DocumentIntegrityEngine.sealReportCard(student, marks, examTerm, sessionYear)
        _documentVerifications.value = listOf(rec) + _documentVerifications.value.filterNot { it.verificationCode == rec.verificationCode }
        viewModelScope.launch { repo.saveDocumentVerification(rec, actorName) }
        return rec
    }

    fun sealFeeReceiptVerification(tx: FeeTransaction): com.example.enterprise.DocumentVerificationRecord {
        val actorName = _currentProfile.value?.userName ?: "Accounts"
        val rec = com.example.enterprise.DocumentIntegrityEngine.sealFeeReceipt(tx)
        _documentVerifications.value = listOf(rec) + _documentVerifications.value.filterNot { it.verificationCode == rec.verificationCode }
        viewModelScope.launch { repo.saveDocumentVerification(rec, actorName) }
        return rec
    }

    fun sealAndExportCertificatePdf(record: CertificateIssueRecord, share: Boolean = false) {
        val actorName = _currentProfile.value?.userName ?: "Principal"
        val ver = com.example.enterprise.DocumentIntegrityEngine.sealCertificate(record)
        _documentVerifications.value = listOf(ver) + _documentVerifications.value.filterNot { it.verificationCode == ver.verificationCode }
        viewModelScope.launch {
            _busyCertificateId.value = record.id
            try {
                repo.saveDocumentVerification(ver, actorName)
                val appContext = getApplication<Application>()
                val pdfBytes = com.example.utils.CampusExtensionsEngine.buildCertificatePdfBytes(record, ver)
                val fileName = "${record.serialNumber}_${record.studentName.replace(" ", "_")}.pdf"
                val savedFile = com.example.utils.DocumentFileHelper.saveBytesToDocuments(appContext, fileName, pdfBytes)
                if (share) {
                    com.example.utils.DocumentFileHelper.shareFile(appContext, savedFile, "application/pdf", "${record.certificateType} (${ver.verificationCode})")
                } else {
                    val opened = com.example.utils.DocumentFileHelper.openFile(appContext, savedFile, "application/pdf")
                    if (!opened) notifyUser("Sealed PDF Saved (${ver.verificationCode})", "Saved ${savedFile.name}")
                }
            } catch (e: Exception) {
                notifyUser("Certificate Export Failed", e.message ?: "Unable to export PDF.", isError = true)
            } finally {
                _busyCertificateId.value = null
            }
        }
    }

    fun handleIncomingDeepLink(rawUri: String) {
        val code = com.example.enterprise.DocumentIntegrityEngine.extractVerifyCode(rawUri)
        if (!code.isNullOrBlank()) {
            _pendingVerifyCodeFromLink.value = code
            verifyPublicDocumentCode(code)
        }
    }

    fun consumePendingVerifyCode() {
        _pendingVerifyCodeFromLink.value = null
    }

    fun verifyPublicDocumentCode(rawCodeOrUrl: String) {
        val clean = rawCodeOrUrl.trim()
        if (clean.isBlank()) {
            notifyUser("Enter Verification Code", "Paste or enter a document code like SAR-RC-...", isError = true)
            return
        }
        viewModelScope.launch {
            _docVerifyBusy.value = true
            try {
                _docVerifyOutcome.value = repo.verifyDocumentByCode(clean)
            } catch (e: Exception) {
                notifyUser("Verification Error", e.message ?: "Unable to check document integrity.", isError = true)
            } finally {
                _docVerifyBusy.value = false
            }
        }
    }

    fun exportOmrScoreToMarksGrid(
        student: StudentRecord,
        subject: String,
        examTerm: String,
        obtainedMarks: Double,
        maxMarks: Int,
    ) {
        val row = MarksEntryRow(
            studentId = student.id,
            rollNo = student.rollNo,
            studentName = student.name,
            className = student.className,
            section = student.section,
            subject = subject,
            examTerm = examTerm,
            theoryMarks = obtainedMarks,
            practicalMarks = 0.0,
            maxTheory = maxMarks.coerceAtLeast(1),
            maxPractical = 0,
            remarks = "OMR Auto-Graded",
        )
        saveMarksBatch(listOf(row), subject, examTerm)
        notifyUser("OMR Score Exported", "${student.name}: ${obtainedMarks.toInt()}/$maxMarks exported to Marks Entry ($subject).")
    }

    fun promoteClassStudents(fromClass: String, toClass: String) {
        val actor = _currentProfile.value ?: return
        if (actor.role != UserRole.PRINCIPAL && actor.role != UserRole.DESIGNER) {
            notifyUser("Principal Access Required", "Only Principal can run bulk promotion.", isError = true)
            return
        }
        val affected = _students.value.filter { it.className == fromClass }
        if (affected.isEmpty()) {
            notifyUser("No Students Found", "No active students in $fromClass.", isError = true)
            return
        }
        val beforeJson = serializeStudentsSnapshotJson(affected)
        val promotedList = affected.map { it.copy(className = toClass) }
        val afterJson = serializeStudentsSnapshotJson(promotedList)
        viewModelScope.launch {
            val snap = com.example.enterprise.SnapshotRollbackEngine.createSnapshot(
                operationType = com.example.enterprise.BulkSnapshotType.CLASS_PROMOTION,
                targetTable = "students",
                summaryLabel = "Promoted ${affected.size} student(s): $fromClass → $toClass",
                actorName = actor.userName,
                actorEmail = actor.email,
                actorRole = actor.role.wireValue,
                affectedCount = affected.size,
                beforeStateJson = beforeJson,
                afterStateJson = afterJson,
            )
            _stateSnapshots.value = repo.saveStateSnapshot(snap)
            _students.value = _students.value.map { if (it.className == fromClass) it.copy(className = toClass) else it }
            repo.promoteStudentsToNextClass(affected.map { it.id }, toClass)
            notifyUser("Class Promoted", "${affected.size} student(s) moved from $fromClass to $toClass (Snapshot saved).")
        }
    }

    fun batchArchiveStudents(studentIds: List<String>, label: String = "Batch Archive") {
        val actor = _currentProfile.value ?: return
        if (actor.role != UserRole.PRINCIPAL && actor.role != UserRole.DESIGNER) {
            notifyUser("Principal Access Required", "Only Principal can run batch archive.", isError = true)
            return
        }
        val idSet = studentIds.toSet()
        val affected = _students.value.filter { it.id in idSet }
        if (affected.isEmpty()) return
        val beforeJson = serializeStudentsSnapshotJson(affected)
        val afterJson = serializeStudentsSnapshotJson(affected.map { it.copy(status = "Archived") })
        viewModelScope.launch {
            val snap = com.example.enterprise.SnapshotRollbackEngine.createSnapshot(
                operationType = com.example.enterprise.BulkSnapshotType.BATCH_DELETE,
                targetTable = "students",
                summaryLabel = "$label · ${affected.size} student(s)",
                actorName = actor.userName,
                actorEmail = actor.email,
                actorRole = actor.role.wireValue,
                affectedCount = affected.size,
                beforeStateJson = beforeJson,
                afterStateJson = afterJson,
            )
            _stateSnapshots.value = repo.saveStateSnapshot(snap)
            _students.value = _students.value.filterNot { it.id in idSet }
            _archivedStudents.value = affected.map { it.copy(status = "Archived") } + _archivedStudents.value
            repo.batchSoftArchiveStudents(studentIds)
            notifyUser("Batch Archived", "${affected.size} student(s) archived with Time-Travel rollback snapshot.")
        }
    }

    fun restoreStateSnapshot(snapshotId: String) {
        val actor = _currentProfile.value ?: return
        if (actor.role != UserRole.PRINCIPAL && actor.role != UserRole.DESIGNER) {
            notifyUser("Principal Only", "Time-Travel Rollback is restricted to Principal.", isError = true)
            return
        }
        val snap = _stateSnapshots.value.firstOrNull { it.snapshotId == snapshotId } ?: return
        viewModelScope.launch {
            try {
                val restoredRows = com.example.enterprise.CanonicalJson.parseArrayOfObjects(snap.beforeStateJson)
                when (snap.operationType) {
                    com.example.enterprise.BulkSnapshotType.MARKS_BATCH_SAVE.name -> {
                        val restored = restoredRows.mapNotNull { m ->
                            val sid = m["student_id"]?.toString() ?: return@mapNotNull null
                            MarksEntryRow(
                                studentId = sid,
                                rollNo = m["roll_no"]?.toString().orEmpty(),
                                studentName = m["student_name"]?.toString().orEmpty(),
                                className = m["class_name"]?.toString().orEmpty(),
                                section = m["section"]?.toString().orEmpty().ifBlank { "A" },
                                subject = m["subject"]?.toString().orEmpty(),
                                examTerm = m["exam_term"]?.toString().orEmpty(),
                                theoryMarks = (m["theory_marks"] as? Number)?.toDouble() ?: 0.0,
                                practicalMarks = (m["practical_marks"] as? Number)?.toDouble() ?: 0.0,
                            )
                        }
                        if (restored.isNotEmpty()) {
                            val subj = restored.first().subject
                            val term = restored.first().examTerm
                            repo.upsertExamMarks(restored, subj, term)
                            val ids = restored.map { it.studentId }.toSet()
                            _marksRows.value = _marksRows.value.filterNot {
                                it.subject.equals(subj, true) && it.examTerm == term && it.studentId in ids
                            } + restored
                        } else {
                            // Snapshot captured empty before_state: remove records introduced in after_state
                            val afterRows = com.example.enterprise.CanonicalJson.parseArrayOfObjects(snap.afterStateJson)
                            val toRemove = afterRows.mapNotNull { m ->
                                val sid = m["student_id"]?.toString() ?: return@mapNotNull null
                                Triple(sid, m["subject"]?.toString().orEmpty(), m["exam_term"]?.toString().orEmpty())
                            }.toSet()
                            _marksRows.value = _marksRows.value.filterNot {
                                Triple(it.studentId, it.subject, it.examTerm) in toRemove
                            }
                        }
                    }
                    com.example.enterprise.BulkSnapshotType.TERM_LEDGER_BATCH.name -> {
                        val restored = restoredRows.mapNotNull { m ->
                            TermLedgerEntryRecord(
                                sessionYear = m["session_year"]?.toString().orEmpty(),
                                className = m["class_name"]?.toString().orEmpty(),
                                section = m["section"]?.toString().orEmpty().ifBlank { "A" },
                                examTerm = m["exam_term"]?.toString().orEmpty(),
                                studentRollNo = m["student_roll_no"]?.toString().orEmpty(),
                                studentName = m["student_name"]?.toString().orEmpty(),
                                subjectName = m["subject_name"]?.toString().orEmpty(),
                                writtenMarks = (m["written_marks"] as? Number)?.toDouble() ?: 0.0,
                                oralMarks = (m["oral_marks"] as? Number)?.toDouble() ?: 0.0,
                                practicalMarks = (m["practical_marks"] as? Number)?.toDouble() ?: 0.0,
                                graceMarks = (m["grace_marks"] as? Number)?.toDouble() ?: 0.0,
                                totalMarks = (m["total_marks"] as? Number)?.toDouble() ?: 0.0,
                            )
                        }
                        if (restored.isNotEmpty()) {
                            erpRepo.upsertTermLedgerRows(restored, actor.userName)
                            _termLedger.value = _termLedger.value.filterNot { t ->
                                restored.any { r ->
                                    r.className == t.className && r.examTerm == t.examTerm &&
                                        r.studentRollNo == t.studentRollNo && r.subjectName == t.subjectName
                                }
                            } + restored
                        }
                    }
                    com.example.enterprise.BulkSnapshotType.CLASS_PROMOTION.name -> {
                        restoredRows.groupBy { it["class_name"]?.toString().orEmpty() }.forEach { (origClass, list) ->
                            val ids = list.mapNotNull { it["id"]?.toString() }
                            if (origClass.isNotBlank() && ids.isNotEmpty()) {
                                repo.promoteStudentsToNextClass(ids, origClass)
                                val idSet = ids.toSet()
                                _students.value = _students.value.map { s ->
                                    if (s.id in idSet) s.copy(className = origClass) else s
                                }
                            }
                        }
                    }
                    com.example.enterprise.BulkSnapshotType.BATCH_DELETE.name -> {
                        val ids = restoredRows.mapNotNull { it["id"]?.toString() }
                        ids.forEach { id ->
                            runCatching {
                                repo.updateStudent(
                                    id,
                                    JSONObject().apply {
                                        put("status", "Active")
                                        put("deleted_at", JSONObject.NULL)
                                    },
                                )
                            }
                        }
                        val restoredIds = ids.toSet()
                        val recovered = _archivedStudents.value.filter { it.id in restoredIds }.map { it.copy(status = "Active", deletedAt = null) }
                        _archivedStudents.value = _archivedStudents.value.filterNot { it.id in restoredIds }
                        _students.value = AcademicLogic.sortStudentsNumerically(_students.value + recovered)
                    }
                    com.example.enterprise.BulkSnapshotType.FEE_SYNC.name -> {
                        val prevReceiptIds = restoredRows.mapNotNull { it["receipt_no"]?.toString() }.toSet()
                        val afterRows = com.example.enterprise.CanonicalJson.parseArrayOfObjects(snap.afterStateJson)
                        val addedReceipts = afterRows.mapNotNull { it["receipt_no"]?.toString() }.filterNot { it in prevReceiptIds }.toSet()
                        _feeTransactions.value = _feeTransactions.value.filterNot { it.receiptNo in addedReceipts }
                    }
                }
                val nowIso = com.example.enterprise.OfflineSyncEngine.formatIsoTimestamp()
                val markedSnap = snap.copy(restoredAtIso = nowIso)
                _stateSnapshots.value = repo.saveStateSnapshot(markedSnap)
                notifyUser("State Restored (1-Click Rollback)", "Reverted ${snap.summaryLabel}.")
            } catch (e: Exception) {
                notifyUser("Rollback Failed", e.message ?: "Unable to restore snapshot.", isError = true)
            }
        }
    }

    private fun serializeMarksEntryRowsJson(rows: List<MarksEntryRow>): String {
        val list = rows.map { r ->
            linkedMapOf<String, Any?>(
                "id" to "${r.studentId}_${r.subject}_${r.examTerm}",
                "student_id" to r.studentId,
                "roll_no" to r.rollNo,
                "student_name" to r.studentName,
                "class_name" to r.className,
                "section" to r.section,
                "subject" to r.subject,
                "exam_term" to r.examTerm,
                "theory_marks" to r.theoryMarks,
                "practical_marks" to r.practicalMarks,
            )
        }
        return com.example.enterprise.CanonicalJson.canonicalize(list)
    }

    private fun serializeTermLedgerJson(rows: List<TermLedgerEntryRecord>): String {
        val list = rows.map { r ->
            linkedMapOf<String, Any?>(
                "id" to "${r.sessionYear}_${r.className}_${r.studentRollNo}_${r.subjectName}",
                "session_year" to r.sessionYear,
                "class_name" to r.className,
                "section" to r.section,
                "exam_term" to r.examTerm,
                "student_roll_no" to r.studentRollNo,
                "student_name" to r.studentName,
                "subject_name" to r.subjectName,
                "written_marks" to r.writtenMarks,
                "oral_marks" to r.oralMarks,
                "practical_marks" to r.practicalMarks,
                "grace_marks" to r.graceMarks,
                "total_marks" to r.totalMarks,
            )
        }
        return com.example.enterprise.CanonicalJson.canonicalize(list)
    }

    private fun serializeFeeTransactionsJson(rows: List<FeeTransaction>): String {
        val list = rows.map { t ->
            linkedMapOf<String, Any?>(
                "id" to t.receiptNo,
                "receipt_no" to t.receiptNo,
                "student_id" to t.studentId,
                "student_name" to t.studentName,
                "class_name" to t.className,
                "amount_paid" to t.amountPaid,
                "payment_mode" to t.paymentMode,
                "fee_months" to t.feeMonths,
            )
        }
        return com.example.enterprise.CanonicalJson.canonicalize(list)
    }

    private fun serializeStudentsSnapshotJson(rows: List<StudentRecord>): String {
        val list = rows.map { s ->
            linkedMapOf<String, Any?>(
                "id" to s.id,
                "admission_no" to s.admissionNo,
                "roll_no" to s.rollNo,
                "name" to s.name,
                "class_name" to s.className,
                "section" to s.section,
                "status" to s.status,
            )
        }
        return com.example.enterprise.CanonicalJson.canonicalize(list)
    }
}
