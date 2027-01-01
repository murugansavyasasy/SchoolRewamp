package com.vs.schoolmessenger.Repository.SchoolServices

import android.app.Activity
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.ClassTestMarkResponse
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.ClassTestResponse
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofResponse
import com.vs.schoolmessenger.Parent.Hostel.Model.ParentHostelDashboard.getParentHostelDashboard
import com.vs.schoolmessenger.Parent.Hostel.Model.ParentHostelDetails.getParentHostelDetails
import com.vs.schoolmessenger.Parent.RaiseConcern.ActionTakenModel.ActionTakenResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.ConcernTypeModel.ConcernTypeResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ParentConcernResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.RaiseParentModel.RaiseConcernResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.RemoveModel.RemoveConcernResponse
import com.vs.schoolmessenger.Repository.RestClient
import com.vs.schoolmessenger.Repository.StatusMessageModel
import com.vs.schoolmessenger.School.ClassTest.Report.DeleteClassTestExamModel.DeleteClassTestResponse
import com.vs.schoolmessenger.School.ClassTest.Report.ExamTestDeleteModel.ExamTestDeleteResponse
import com.vs.schoolmessenger.School.ClassTest.Report.Model.ExamlistModelResponse
import com.vs.schoolmessenger.School.ClassTest.Review.Model.CreateClassTestResponse
import com.vs.schoolmessenger.School.ClassTest.Subject.ModelClass.Subjectlistresponse
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.Model.ClassEntryMarkResponse
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.Model.UploadMarksClassEntryResponse
import com.vs.schoolmessenger.School.DailyCollection.FeeDiscount.Model.DiscountReport.DiscountReportResponse
import com.vs.schoolmessenger.School.DailyCollection.FeeDiscount.Model.DiscountTypeList.DiscountTypeResponse
import com.vs.schoolmessenger.School.ExamMarkUpload.CommonRemarksModel.CommonRemarksResponse
import com.vs.schoolmessenger.School.ExamMarkUpload.ExamAnalysis.Model.AcademicAnalysisResponse
import com.vs.schoolmessenger.School.ExamReview.AnalysisSetResponseModel.AnalysisSetsResponse
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.StudentAnalysisResponse
import com.vs.schoolmessenger.School.Homework.HomeworkSubmissionListModel.GetHomeWorkSubmissionList
import com.vs.schoolmessenger.School.Hostel.Model.AttendanceHistory.getSchoolHostelAttendanceReport
import com.vs.schoolmessenger.School.Hostel.Model.RoomAttendance.HostelAttendanceSessionType.getHostelAttendanceSession
import com.vs.schoolmessenger.School.Hostel.Model.HostelDashboard.getHostelDashboard
import com.vs.schoolmessenger.School.Hostel.Model.HostelList.getHostelList
import com.vs.schoolmessenger.School.Hostel.Model.OutPassRequest.OutpassRequestList.getSchoolHostelOutpassRequest
import com.vs.schoolmessenger.School.Hostel.Model.OutPassRequest.OutpassUpdateStatus.schoolHostelOutpassUpdateStatus
import com.vs.schoolmessenger.School.Hostel.Model.RoomAttendance.HostelRoomAttendanceStudentList.getHostelStudentRoomAttendance
import com.vs.schoolmessenger.School.Hostel.Model.RoomAttendance.RoomMarkAttendance.hostelMarkAttendanceRespone
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.School.Library.BookStudentsModel.StudentIssuedBooksResponse
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountResponse
import com.vs.schoolmessenger.School.Library.Model.IssuedBooksResponse
import com.vs.schoolmessenger.School.Library.PaymentDetailsModel.PaymentDetailsResponse
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionResponse
import com.vs.schoolmessenger.School.StudentReport.ProfileUpdateModel.StudentProfileUpdateResponse
import com.vs.schoolmessenger.School.StudentReport.StudentFeeDetails.Model.FeeDetailsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewAttendancePercentageResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewLeaveRequestsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView.OneViewAttendanceWellbeingResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Transport.OneViewTransportResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Hostel.OneViewHostelResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates.OneViewCertificatesResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewAccomplishmentsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewIncidentsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamAnalyticsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewDiscountsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeeDetailsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewOnlinePaymentsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewReceiptsResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView.OneViewCertificateExamResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView.OneViewFeeSummaryResponse
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileResponse
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestResponse
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class SchoolServicesTwo {
    var client_auth: RestClient

    var isGetSubmissionList: MutableLiveData<GetHomeWorkSubmissionList?>
    var isGetHostelList: MutableLiveData<getHostelList?>
    var isGetHostelDashboardDetails: MutableLiveData<getHostelDashboard?>
    var isGetHostelAttendanceSession: MutableLiveData<getHostelAttendanceSession?>
    var isGetHostelAttendanceStudentList: MutableLiveData<getHostelStudentRoomAttendance?>
    var isHostelMarkAttendance: MutableLiveData<hostelMarkAttendanceRespone?>
    var isHostelSchoolOutpassRequest: MutableLiveData<getSchoolHostelOutpassRequest?>
    var isGetSchoolHostelAttendanceReport: MutableLiveData<getSchoolHostelAttendanceReport?>
    var schoolHostelOutpassUpdateStatus: MutableLiveData<schoolHostelOutpassUpdateStatus?>
    var getParentHostelDetails: MutableLiveData<getParentHostelDetails?>
    var getParentHostelDashboard: MutableLiveData<getParentHostelDashboard?>
    var isSectionwisesubjectsdetail: MutableLiveData<Subjectlistresponse?>
    var isClassTestResponse: MutableLiveData<ClassTestResponse?>
    var isViewClassTestResponse: MutableLiveData<ClassTestMarkResponse?>
    var isCreateClasstest: MutableLiveData<CreateClassTestResponse?>
    var isgetExamreportdetails: MutableLiveData<ExamlistModelResponse?>
    var isputExamDelete: MutableLiveData<ExamTestDeleteResponse?>
    var isputClassTestDelete: MutableLiveData<DeleteClassTestResponse?>
    var isexamDetailsMark: MutableLiveData<ClassEntryMarkResponse?>
    var isexamdetailsmarkpost: MutableLiveData<UploadMarksClassEntryResponse?>
    var isExamtestAnalysis: MutableLiveData<StudentAnalysisResponse?>
    var isExamtestAnalysisSets: MutableLiveData<AnalysisSetsResponse?>
    var isRaiseConcernType: MutableLiveData<ConcernTypeResponse?>
    var isParentConcernlist: MutableLiveData<ParentConcernResponse?>
    var isRaiseParentConcern: MutableLiveData<RaiseConcernResponse?>
    var isActionTakenConcern: MutableLiveData<ActionTakenResponse?>
    var isRemoveConcern: MutableLiveData<RemoveConcernResponse?>
    var isPaymentProof: MutableLiveData<PaymentProofResponse?>
    var getexamanalysis: MutableLiveData<AcademicAnalysisResponse?>
    var getcommonremarks: MutableLiveData<CommonRemarksResponse?>
    var isupdateporiflestudent: MutableLiveData<StudentProfileUpdateResponse?>
    var isUpdateStudnetFeeDetails: MutableLiveData<FeeDetailsResponse?>
    var isDiscountFeeDetails: MutableLiveData<DiscountReportResponse?>
    var isDiscountType: MutableLiveData<DiscountTypeResponse?>
    var getissuedbookstaff: MutableLiveData<IssuedBooksResponse?>
    var getissuedbookstudents: MutableLiveData<StudentIssuedBooksResponse?>
    var gettransactionhistory: MutableLiveData<LibraryTransactionResponse?>
    var getfineamountreport: MutableLiveData<LibraryFineAmountResponse?>
    var libpaymentdetails: MutableLiveData<PaymentDetailsResponse?>
    var oneViewProfile: MutableLiveData<OneViewProfileResponse?>
    var oneViewAttendanceWellbeing: MutableLiveData<OneViewAttendanceWellbeingResponse?>
    var oneViewCertificateExam: MutableLiveData<OneViewCertificateExamResponse?>
    var oneViewFeeSummary: MutableLiveData<OneViewFeeSummaryResponse?>
    var oneViewLeaveRequests: MutableLiveData<OneViewLeaveRequestsResponse?>
    var oneViewAttendancePercentage: MutableLiveData<OneViewAttendancePercentageResponse?>
    var oneViewTransport: MutableLiveData<OneViewTransportResponse?>
    var oneViewHostel: MutableLiveData<OneViewHostelResponse?>
    var oneViewCertificates: MutableLiveData<OneViewCertificatesResponse?>
    var oneViewAccomplishments: MutableLiveData<OneViewAccomplishmentsResponse?>
    var oneViewIncidents: MutableLiveData<OneViewIncidentsResponse?>
    var oneViewExamAnalytics: MutableLiveData<OneViewExamAnalyticsResponse?>
    var oneViewFeeDetails: MutableLiveData<OneViewFeeDetailsResponse?>
    var oneViewReceipts: MutableLiveData<OneViewReceiptsResponse?>
    var oneViewOnlinePayments: MutableLiveData<OneViewOnlinePaymentsResponse?>
    var oneViewDiscounts: MutableLiveData<OneViewDiscountsResponse?>
    var principalRequestList: MutableLiveData<PrincipalRequestResponse?>
    var updateCcSettings: MutableLiveData<StatusMessageModel?>


    init {
        client_auth = RestClient()

        isGetSubmissionList = MutableLiveData()
        isGetHostelList = MutableLiveData()
        isGetHostelDashboardDetails = MutableLiveData()
        isGetHostelAttendanceSession = MutableLiveData()
        isGetHostelAttendanceStudentList = MutableLiveData()
        isHostelMarkAttendance = MutableLiveData()
        isHostelSchoolOutpassRequest = MutableLiveData()
        isGetSchoolHostelAttendanceReport = MutableLiveData()
        schoolHostelOutpassUpdateStatus = MutableLiveData()
        getParentHostelDetails = MutableLiveData()
        getParentHostelDashboard = MutableLiveData()
        isSectionwisesubjectsdetail = MutableLiveData()
        isClassTestResponse = MutableLiveData()
        isViewClassTestResponse = MutableLiveData()
        isCreateClasstest = MutableLiveData()
        isgetExamreportdetails = MutableLiveData()
        isputExamDelete = MutableLiveData()
        isputClassTestDelete = MutableLiveData()
        isexamDetailsMark = MutableLiveData()
        isexamdetailsmarkpost = MutableLiveData()
        isExamtestAnalysis = MutableLiveData()
        isExamtestAnalysisSets = MutableLiveData()
        isRaiseConcernType = MutableLiveData()
        isParentConcernlist = MutableLiveData()
        isRaiseParentConcern = MutableLiveData()
        isActionTakenConcern = MutableLiveData()
        isRemoveConcern = MutableLiveData()
        isPaymentProof = MutableLiveData()
        getexamanalysis = MutableLiveData()
        getcommonremarks = MutableLiveData()
        isupdateporiflestudent = MutableLiveData()
        isUpdateStudnetFeeDetails = MutableLiveData()
        isDiscountFeeDetails = MutableLiveData()
        isDiscountType = MutableLiveData()
        getissuedbookstaff = MutableLiveData()
        getissuedbookstudents = MutableLiveData()
        gettransactionhistory = MutableLiveData()
        getfineamountreport = MutableLiveData()
        libpaymentdetails = MutableLiveData()
        oneViewProfile = MutableLiveData()
        oneViewAttendanceWellbeing = MutableLiveData()
        oneViewCertificateExam = MutableLiveData()
        oneViewFeeSummary = MutableLiveData()
        oneViewLeaveRequests = MutableLiveData()
        oneViewAttendancePercentage = MutableLiveData()
        oneViewTransport = MutableLiveData()
        oneViewHostel = MutableLiveData()
        oneViewCertificates = MutableLiveData()
        oneViewAccomplishments = MutableLiveData()
        oneViewIncidents = MutableLiveData()
        oneViewExamAnalytics = MutableLiveData()
        oneViewFeeDetails = MutableLiveData()
        oneViewReceipts = MutableLiveData()
        oneViewOnlinePayments = MutableLiveData()
        oneViewDiscounts = MutableLiveData()
        principalRequestList = MutableLiveData()
        updateCcSettings = MutableLiveData()

    }

    fun getHomeworkSubmissionList(
        isToken: String, id: String, activity: Activity
    ) {
        RestClient.Companion.apiInterfaces.getHomeworkSubmissionList(isToken,id)
            ?.enqueue(object : Callback<GetHomeWorkSubmissionList?> {
                override fun onResponse(
                    call: Call<GetHomeWorkSubmissionList?>, response: Response<GetHomeWorkSubmissionList?>
                ) {
                    Log.d(
                        "GetHomeWorkSubmissionList", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isGetSubmissionList.postValue(response.body())
                        }
                    } else {
                        isGetSubmissionList.postValue(null)
                    }
                }

                override fun onFailure(call: Call<GetHomeWorkSubmissionList?>, t: Throwable) {
                    isGetSubmissionList.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHomeworkSubmissionListLiveData: LiveData<GetHomeWorkSubmissionList?>
        get() = isGetSubmissionList

    fun getHostelList(
        isToken: String, activity: Activity
    ) {
        RestClient.Companion.apiInterfaces.getHotelList(isToken)
            ?.enqueue(object : Callback<getHostelList?> {
                override fun onResponse(
                    call: Call<getHostelList?>, response: Response<getHostelList?>
                ) {
                    Log.d(
                        "getHostelList", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isGetHostelList.postValue(response.body())
                        }
                    } else {
                        isGetHostelList.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getHostelList?>, t: Throwable) {
                    isGetHostelList.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHostelListLiveData: LiveData<getHostelList?>
        get() = isGetHostelList



    fun getHostelDashboardDetails(
        isToken: String, hostel_id : String,academic_year_id :String,activity: Activity
    ) {
        RestClient.Companion.apiInterfaces.getHostelDasboard(isToken,hostel_id,academic_year_id )
            ?.enqueue(object : Callback<getHostelDashboard?> {
                override fun onResponse(
                    call: Call<getHostelDashboard?>, response: Response<getHostelDashboard?>
                ) {
                    Log.d(
                        "getHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isGetHostelDashboardDetails.postValue(response.body())
                        }
                    } else {
                        isGetHostelDashboardDetails.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getHostelDashboard?>, t: Throwable) {
                    isGetHostelDashboardDetails.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHostelDashboardDetailsLiveData: LiveData<getHostelDashboard?>
        get() = isGetHostelDashboardDetails


    fun getHostelAttendanceSession(
        isToken: String,activity: Activity
    ) {
        RestClient.Companion.apiInterfaces.getHostelAttendanceSession(isToken)
            ?.enqueue(object : Callback<getHostelAttendanceSession?> {
                override fun onResponse(
                    call: Call<getHostelAttendanceSession?>, response: Response<getHostelAttendanceSession?>
                ) {
                    Log.d(
                        "getHostelAttendanceSession", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isGetHostelAttendanceSession.postValue(response.body())
                        }
                    } else {
                        isGetHostelAttendanceSession.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getHostelAttendanceSession?>, t: Throwable) {
                    isGetHostelAttendanceSession.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHostelAttendanceSessionLiveData: LiveData<getHostelAttendanceSession?>
        get() = isGetHostelAttendanceSession


    fun getHostelAttendanceRoomStudentList(
        isToken: String,hostel_id : String, room_id: String, academic_year_id :String, date : String,session_type_id:String,activity: Activity
    ) {

        RestClient.Companion.apiInterfaces.getHostelAttendanceRoomStudentList(isToken,hostel_id,room_id,academic_year_id,date,session_type_id)
            ?.enqueue(object : Callback<getHostelStudentRoomAttendance?> {
                override fun onResponse(
                    call: Call<getHostelStudentRoomAttendance?>, response: Response<getHostelStudentRoomAttendance?>
                ) {
                    Log.d(
                        "getHostelStudentRoomAttendance", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isGetHostelAttendanceStudentList.postValue(response.body())
                        }
                    } else {
                        isGetHostelAttendanceStudentList.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getHostelStudentRoomAttendance?>, t: Throwable) {
                    isGetHostelAttendanceStudentList.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHostelAttendanceRoomStudentListLiveData: LiveData<getHostelStudentRoomAttendance?>
        get() = isGetHostelAttendanceStudentList

    fun hostelMarkAtttendance(
        isToken: String,
        jsonObject: JsonObject,activity: Activity
    ) {

        RestClient.Companion.apiInterfaces.hostelMarkAttendance(isToken,jsonObject)
            ?.enqueue(object : Callback<hostelMarkAttendanceRespone?> {
                override fun onResponse(
                    call: Call<hostelMarkAttendanceRespone?>, response: Response<hostelMarkAttendanceRespone?>
                ) {
                    Log.d(
                        "isHostelMarkAttendance", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isHostelMarkAttendance.postValue(response.body())
                        }
                    } else {
                        isHostelMarkAttendance.postValue(null)
                    }
                }

                override fun onFailure(call: Call<hostelMarkAttendanceRespone?>, t: Throwable) {
                    isHostelMarkAttendance.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHotelMarkAttendanceLiveData: LiveData<hostelMarkAttendanceRespone?>
        get() = isHostelMarkAttendance



    fun getHostelSchoolOutpassRequestList(
        isToken: String, year_id  : String, month_id : String, hostel_id  :String, academic_year_id  : String, activity: Activity
    ) {

        RestClient.Companion.apiInterfaces.getHostelSchoolOutpassList(isToken,year_id,month_id,hostel_id,academic_year_id)
            ?.enqueue(object : Callback<getSchoolHostelOutpassRequest?> {
                override fun onResponse(
                    call: Call<getSchoolHostelOutpassRequest?>, response: Response<getSchoolHostelOutpassRequest?>
                ) {
                    Log.d(
                        "getSchoolHostelOutpassRequest", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isHostelSchoolOutpassRequest.postValue(response.body())
                        }
                    } else {
                        isHostelSchoolOutpassRequest.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getSchoolHostelOutpassRequest?>, t: Throwable) {
                    isHostelSchoolOutpassRequest.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHotelSchoolOutpassRequestLiveData: LiveData<getSchoolHostelOutpassRequest?>
        get() = isHostelSchoolOutpassRequest

 fun getSchoolHostelAttendanceReport(
     isToken: String, hostel_id : String, date: String, academic_year_id:String,activity: Activity
    ) {

        RestClient.Companion.apiInterfaces.getHostelSchoolAttendanceReport(isToken,hostel_id,date,academic_year_id)
            ?.enqueue(object : Callback<getSchoolHostelAttendanceReport?> {
                override fun onResponse(
                    call: Call<getSchoolHostelAttendanceReport?>, response: Response<getSchoolHostelAttendanceReport?>
                ) {
                    Log.d(
                        "getSchoolHostelAttendanceReport", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isGetSchoolHostelAttendanceReport.postValue(response.body())
                        }
                    } else {
                        isGetSchoolHostelAttendanceReport.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getSchoolHostelAttendanceReport?>, t: Throwable) {
                    isGetSchoolHostelAttendanceReport.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isHotelSchoolAttendanceReportLiveData: LiveData<getSchoolHostelAttendanceReport?>
        get() = isGetSchoolHostelAttendanceReport




    fun schoolHostelOutpassUpdateStatus(
        isToken: String,
        isSchoolHostelOutpassStatus: LeaveApproveRequest,activity: Activity
    ) {

        RestClient.Companion.apiInterfaces.isSchoolHostelOutpassUpdateStatus(isToken,isSchoolHostelOutpassStatus)
            ?.enqueue(object : Callback<schoolHostelOutpassUpdateStatus?> {
                override fun onResponse(
                    call: Call<schoolHostelOutpassUpdateStatus?>, response: Response<schoolHostelOutpassUpdateStatus?>
                ) {
                    Log.d(
                        "schoolHostelOutpassUpdateStatus", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            schoolHostelOutpassUpdateStatus.postValue(response.body())
                        }
                    } else {
                        schoolHostelOutpassUpdateStatus.postValue(null)
                    }
                }

                override fun onFailure(call: Call<schoolHostelOutpassUpdateStatus?>, t: Throwable) {
                    schoolHostelOutpassUpdateStatus.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isSchoolHostelOutpassUpdateStatusLiveData: LiveData<schoolHostelOutpassUpdateStatus?>
        get() = schoolHostelOutpassUpdateStatus




    fun getParentHostelDetails(
        isToken: String ,activity: Activity
    ) {

        RestClient.Companion.apiInterfaces.getParentHostelDetails(isToken)
            ?.enqueue(object : Callback<getParentHostelDetails?> {
                override fun onResponse(
                    call: Call<getParentHostelDetails?>, response: Response<getParentHostelDetails?>
                ) {
                    Log.d(
                        "getParentHostelDetails", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getParentHostelDetails.postValue(response.body())
                        }
                    } else {
                        getParentHostelDetails.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getParentHostelDetails?>, t: Throwable) {
                    getParentHostelDetails.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isParentHotelDetailsLiveData: LiveData<getParentHostelDetails?>
        get() = getParentHostelDetails



    fun isGetParentHostelDashboard(
        isToken: String,hostel_id : Int,year_id : Int,month_id  : Int,country_id  : String,activity: Activity) {

        RestClient.Companion.apiInterfaces.parentHostelDashboard(isToken,hostel_id,year_id,month_id,country_id)
            ?.enqueue(object : Callback<getParentHostelDashboard?> {
                override fun onResponse(
                    call: Call<getParentHostelDashboard?>, response: Response<getParentHostelDashboard?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getParentHostelDashboard.postValue(response.body())
                        }
                    } else {
                        getParentHostelDashboard.postValue(null)
                    }
                }

                override fun onFailure(call: Call<getParentHostelDashboard?>, t: Throwable) {
                    getParentHostelDashboard.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isParentHotelDashBoardLiveData: LiveData<getParentHostelDashboard?>
        get() = getParentHostelDashboard





    fun isSectionwisesubjectsdetail(
        isToken: String,section_ids : String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isgetSectionWiseSubjects(isToken,section_ids)
            ?.enqueue(object : Callback<Subjectlistresponse?> {
                override fun onResponse(
                    call: Call<Subjectlistresponse?>, response: Response<Subjectlistresponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isSectionwisesubjectsdetail.postValue(response.body())
                        }
                    } else {
                        isSectionwisesubjectsdetail.postValue(null)
                    }
                }

                override fun onFailure(call: Call<Subjectlistresponse?>, t: Throwable) {
                    isSectionwisesubjectsdetail.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isSectionwisesubjectsdetailLiveData: LiveData<Subjectlistresponse?>
        get() = isSectionwisesubjectsdetail


    fun isClassTesFortStudent(
        isToken: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isClassTestStudent(isToken)
            ?.enqueue(object : Callback<ClassTestResponse?> {
                override fun onResponse(
                    call: Call<ClassTestResponse?>, response: Response<ClassTestResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isClassTestResponse.postValue(response.body())
                        }
                    } else {
                        isClassTestResponse.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ClassTestResponse?>, t: Throwable) {
                    isClassTestResponse.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isClassTestResponselLiveData: LiveData<ClassTestResponse?>
        get() = isClassTestResponse

    fun isViewClassTesFortStudent(
        isToken: String, isClassTestId: String, activity: Activity) {
        RestClient.Companion.apiInterfaces.isViewClassTestStudent(isToken,isClassTestId)
            ?.enqueue(object : Callback<ClassTestMarkResponse?> {
                override fun onResponse(
                    call: Call<ClassTestMarkResponse?>, response: Response<ClassTestMarkResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isViewClassTestResponse.postValue(response.body())
                        }
                    } else {
                        isViewClassTestResponse.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ClassTestMarkResponse?>, t: Throwable) {
                    isViewClassTestResponse.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isViewClassTestResponselLiveData: LiveData<ClassTestMarkResponse?>
        get() = isViewClassTestResponse




    fun isCreateClasstest(
        isToken: String,jsonArray: JsonArray) {
        RestClient.Companion.apiInterfaces.ispostCreateClasstest(isToken,jsonArray)
            ?.enqueue(object : Callback<CreateClassTestResponse?> {
                override fun onResponse(
                    call: Call<CreateClassTestResponse?>, response: Response<CreateClassTestResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isCreateClasstest.postValue(response.body())
                        }
                    } else {
                        isCreateClasstest.postValue(null)
                    }
                }

                override fun onFailure(call: Call<CreateClassTestResponse?>, t: Throwable) {
                    isCreateClasstest.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isCreateClasstestLiveData: LiveData<CreateClassTestResponse?>
        get() = isCreateClasstest




    fun isgetExamreportdetails(
        isToken: String, class_test_id: String,exam_date: String,academic_year_id: String, activity: Activity) {
        RestClient.Companion.apiInterfaces.isgetExamreportdetails(isToken,class_test_id,exam_date,academic_year_id)
            ?.enqueue(object : Callback<ExamlistModelResponse?> {
                override fun onResponse(
                    call: Call<ExamlistModelResponse?>, response: Response<ExamlistModelResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isgetExamreportdetails.postValue(response.body())
                        }
                    } else {
                        isgetExamreportdetails.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ExamlistModelResponse?>, t: Throwable) {
                    isgetExamreportdetails.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isgetExamreportdetailsLiveData: LiveData<ExamlistModelResponse?>
        get() = isgetExamreportdetails


    fun isputExamDelete(
        isToken: String, jsonObject: JsonObject , activity: Activity) {
        RestClient.Companion.apiInterfaces.isputExamDelete(isToken,jsonObject)
            ?.enqueue(object : Callback<ExamTestDeleteResponse?> {
                override fun onResponse(
                    call: Call<ExamTestDeleteResponse?>, response: Response<ExamTestDeleteResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isputExamDelete.postValue(response.body())
                        }
                    } else {
                        isputExamDelete.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ExamTestDeleteResponse?>, t: Throwable) {
                    isputExamDelete.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isputExamDeleteLiveData: LiveData<ExamTestDeleteResponse?>
        get() = isputExamDelete


    fun isputClassTestDelete(
        isToken: String, jsonObject: JsonObject , activity: Activity) {
        RestClient.Companion.apiInterfaces.isputClassTestDelete(isToken,jsonObject)
            ?.enqueue(object : Callback<DeleteClassTestResponse?> {
                override fun onResponse(
                    call: Call<DeleteClassTestResponse?>, response: Response<DeleteClassTestResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isputClassTestDelete.postValue(response.body())
                        }
                    } else {
                        isputClassTestDelete.postValue(null)
                    }
                }

                override fun onFailure(call: Call<DeleteClassTestResponse?>, t: Throwable) {
                    isputClassTestDelete.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isputClassTestDeleteLiveData: LiveData<DeleteClassTestResponse?>
        get() = isputClassTestDelete



    fun isexamDetailsMark(
        isToken: String, class_test_id: String ,section_id: String,class_test_subject_id: String, activity: Activity) {
        RestClient.Companion.apiInterfaces.isexamDetailsMark(isToken,class_test_id,section_id,class_test_subject_id)
            ?.enqueue(object : Callback<ClassEntryMarkResponse?> {
                override fun onResponse(
                    call: Call<ClassEntryMarkResponse?>, response: Response<ClassEntryMarkResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isexamDetailsMark.postValue(response.body())
                        }
                    } else {
                        isexamDetailsMark.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ClassEntryMarkResponse?>, t: Throwable) {
                    isexamDetailsMark.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isexamDetailsMarkLiveData: LiveData<ClassEntryMarkResponse?>
        get() = isexamDetailsMark



    fun isexamdetailsmarkpost(
        isToken: String,jsonObject: JsonObject) {
        RestClient.Companion.apiInterfaces.isexamdetailsmarkpost(isToken,jsonObject)
            ?.enqueue(object : Callback<UploadMarksClassEntryResponse?> {
                override fun onResponse(
                    call: Call<UploadMarksClassEntryResponse?>, response: Response<UploadMarksClassEntryResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isexamdetailsmarkpost.postValue(response.body())
                        }
                    } else {
                        isexamdetailsmarkpost.postValue(null)
                    }
                }

                override fun onFailure(call: Call<UploadMarksClassEntryResponse?>, t: Throwable) {
                    isexamdetailsmarkpost.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isexamdetailsmarkpostLiveData: LiveData<UploadMarksClassEntryResponse?>
        get() = isexamdetailsmarkpost



    fun isExamtestAnalysis(
        isToken: String,student_id: String,analysis_set_id: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isExamtestAnalysis(isToken,student_id,analysis_set_id)
            ?.enqueue(object : Callback<StudentAnalysisResponse?> {
                override fun onResponse(
                    call: Call<StudentAnalysisResponse?>, response: Response<StudentAnalysisResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isExamtestAnalysis.postValue(response.body())
                        }
                    } else {
                        isExamtestAnalysis.postValue(null)
                    }
                }

                override fun onFailure(call: Call<StudentAnalysisResponse?>, t: Throwable) {
                    isExamtestAnalysis.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isExamtestAnalysisLiveData: LiveData<StudentAnalysisResponse?>
        get() = isExamtestAnalysis



    fun isExamtestAnalysisSets(
        isToken: String,class_id: String,section_id: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isExamtestAnalysisSets(isToken,class_id,section_id)
            ?.enqueue(object : Callback<AnalysisSetsResponse?> {
                override fun onResponse(
                    call: Call<AnalysisSetsResponse?>, response: Response<AnalysisSetsResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isExamtestAnalysisSets.postValue(response.body())
                        }
                    } else {
                        isExamtestAnalysisSets.postValue(null)
                    }
                }

                override fun onFailure(call: Call<AnalysisSetsResponse?>, t: Throwable) {
                    isExamtestAnalysisSets.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isExamtestAnalysisSetsLiveData: LiveData<AnalysisSetsResponse?>
        get() = isExamtestAnalysisSets


    fun isRaiseConcernType(
        isToken: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isRaiseConcernType(isToken)
            ?.enqueue(object : Callback<ConcernTypeResponse?> {
                override fun onResponse(
                    call: Call<ConcernTypeResponse?>, response: Response<ConcernTypeResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isRaiseConcernType.postValue(response.body())
                        }
                    } else {
                        isRaiseConcernType.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ConcernTypeResponse?>, t: Throwable) {
                    isRaiseConcernType.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isRaiseConcernTypeLiveData: LiveData<ConcernTypeResponse?>
        get() = isRaiseConcernType



    fun isParentConcernlist(
        isToken: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isParentConcernlist(isToken)
            ?.enqueue(object : Callback<ParentConcernResponse?> {
                override fun onResponse(
                    call: Call<ParentConcernResponse?>, response: Response<ParentConcernResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isParentConcernlist.postValue(response.body())
                        }
                    } else {
                        isParentConcernlist.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ParentConcernResponse?>, t: Throwable) {
                    isParentConcernlist.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isParentConcernlistLiveData: LiveData<ParentConcernResponse?>
        get() = isParentConcernlist


    fun isRaiseParentConcern(
        isToken: String,jsonObject: JsonObject,activity: Activity) {
        RestClient.Companion.apiInterfaces.isRaiseParentConcern(isToken,jsonObject)
            ?.enqueue(object : Callback<RaiseConcernResponse?> {
                override fun onResponse(
                    call: Call<RaiseConcernResponse?>, response: Response<RaiseConcernResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isRaiseParentConcern.postValue(response.body())
                        }
                    } else {
                        isRaiseParentConcern.postValue(null)
                    }
                }

                override fun onFailure(call: Call<RaiseConcernResponse?>, t: Throwable) {
                    isRaiseParentConcern.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isRaiseParentConcernLiveData: LiveData<RaiseConcernResponse?>
        get() = isRaiseParentConcern

    fun isActionTakenConcern(
        isToken: String,jsonObject: JsonObject,activity: Activity) {
        RestClient.Companion.apiInterfaces.isActionTakenConcern(isToken,jsonObject)
            ?.enqueue(object : Callback<ActionTakenResponse?> {
                override fun onResponse(
                    call: Call<ActionTakenResponse?>, response: Response<ActionTakenResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isActionTakenConcern.postValue(response.body())
                        }
                    } else {
                        isActionTakenConcern.postValue(null)
                    }
                }

                override fun onFailure(call: Call<ActionTakenResponse?>, t: Throwable) {
                    isActionTakenConcern.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isActionTakenConcernLiveData: LiveData<ActionTakenResponse?>
        get() = isActionTakenConcern


    fun isRemoveConcern(
        isToken: String,jsonObject: JsonObject,activity: Activity) {
        RestClient.Companion.apiInterfaces.isRemoveConcern(isToken,jsonObject)
            ?.enqueue(object : Callback<RemoveConcernResponse?> {
                override fun onResponse(
                    call: Call<RemoveConcernResponse?>, response: Response<RemoveConcernResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isRemoveConcern.postValue(response.body())
                        }
                    } else {
                        isRemoveConcern.postValue(null)
                    }
                }

                override fun onFailure(call: Call<RemoveConcernResponse?>, t: Throwable) {
                    isRemoveConcern.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isRemoveConcernLiveData: LiveData<RemoveConcernResponse?>
        get() = isRemoveConcern




    fun isPaymentProof(
        isToken: String,country_id: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.isPaymentProof(isToken,country_id)
            ?.enqueue(object : Callback<PaymentProofResponse?> {
                override fun onResponse(
                    call: Call<PaymentProofResponse?>, response: Response<PaymentProofResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isPaymentProof.postValue(response.body())
                        }
                    } else {
                        isPaymentProof.postValue(null)
                    }
                }

                override fun onFailure(call: Call<PaymentProofResponse?>, t: Throwable) {
                    isPaymentProof.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isPaymentProofLiveData: LiveData<PaymentProofResponse?>
        get() = isPaymentProof



    fun getexamanalysis(
        isToken: String,exam_id: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.getexamanalysis(isToken,exam_id)
            ?.enqueue(object : Callback<AcademicAnalysisResponse?> {
                override fun onResponse(
                    call: Call<AcademicAnalysisResponse?>, response: Response<AcademicAnalysisResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getexamanalysis.postValue(response.body())
                        }
                    } else {
                        getexamanalysis.postValue(null)
                    }
                }

                override fun onFailure(call: Call<AcademicAnalysisResponse?>, t: Throwable) {
                    getexamanalysis.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val getexamanalysisLiveData: LiveData<AcademicAnalysisResponse?>
        get() = getexamanalysis



    fun getcommonremarks(
        isToken: String,standard_id: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.getcommonremarks(isToken,standard_id)
            ?.enqueue(object : Callback<CommonRemarksResponse?> {
                override fun onResponse(
                    call: Call<CommonRemarksResponse?>, response: Response<CommonRemarksResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getcommonremarks.postValue(response.body())
                        }
                    } else {
                        getcommonremarks.postValue(null)
                    }
                }

                override fun onFailure(call: Call<CommonRemarksResponse?>, t: Throwable) {
                    getcommonremarks.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val getcommonremarksLiveData: LiveData<CommonRemarksResponse?>
        get() = getcommonremarks




    fun isupdateporiflestudent(
        isToken: String,jsonObject: JsonObject,activity: Activity) {
        RestClient.Companion.apiInterfaces.isupdateporiflestudent(isToken,jsonObject)
            ?.enqueue(object : Callback<StudentProfileUpdateResponse?> {
                override fun onResponse(
                    call: Call<StudentProfileUpdateResponse?>, response: Response<StudentProfileUpdateResponse?>
                ) {
                    Log.d(
                        "getParentHostelDashboard", response.code().toString() + " - " + response.toString()
                    )
                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isupdateporiflestudent.postValue(response.body())
                        }
                    } else {
                        isupdateporiflestudent.postValue(null)
                    }
                }

                override fun onFailure(call: Call<StudentProfileUpdateResponse?>, t: Throwable) {
                    isupdateporiflestudent.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isupdateporiflestudentLiveData: LiveData<StudentProfileUpdateResponse?>
        get() = isupdateporiflestudent

    fun StudentFeeDetails(
        isToken: String, student_id: Int,academic_year_id : Int,country_id  : Int,activity: Activity) {
        RestClient.Companion.apiInterfaces.getStudentFeeDetails(isToken,student_id,academic_year_id,country_id)
            ?.enqueue(object : Callback<FeeDetailsResponse?> {
                override fun onResponse(
                    call: Call<FeeDetailsResponse?>, response: Response<FeeDetailsResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isUpdateStudnetFeeDetails.postValue(response.body())
                        }
                    } else {
                        isUpdateStudnetFeeDetails.postValue(null)
                    }
                }

                override fun onFailure(call: Call<FeeDetailsResponse?>, t: Throwable) {
                    isUpdateStudnetFeeDetails.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isStudentFeeDetailsLiveData: LiveData<FeeDetailsResponse?>
        get() = isUpdateStudnetFeeDetails

    fun FeeDiscountDetails(
        isToken: String, academic_year_id : String, country_id  : String?, class_id:String?, type:String?, section_id: String?,discount_type_id: String?,from_date: String?,to_date: String?, activity: Activity) {

        RestClient.apiInterfaces.getFeeDiscount(
            token = isToken,
            academic_year_id = academic_year_id,
            country_id = country_id?.takeIf { it.isNotBlank() },
            type = type?.takeIf { it.isNotBlank() },
            class_id = class_id?.takeIf { it.isNotBlank() },
            section_id = section_id?.takeIf { it.isNotBlank() },
            discount_type_id = discount_type_id?.takeIf { it.isNotBlank() },
            from_date = from_date?.takeIf { it.isNotBlank() },
            to_date = to_date?.takeIf { it.isNotBlank() }

        )?.enqueue(object : Callback<DiscountReportResponse?> {
                override fun onResponse(
                    call: Call<DiscountReportResponse?>, response: Response<DiscountReportResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isDiscountFeeDetails.postValue(response.body())
                        }
                    } else {
                        isDiscountFeeDetails.postValue(null)
                    }
                }

                override fun onFailure(call: Call<DiscountReportResponse?>, t: Throwable) {
                    isDiscountFeeDetails.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isFeeDiscountDetailsLiveData: LiveData<DiscountReportResponse?>
        get() = isDiscountFeeDetails




    fun DiscountType(
        isToken: String, type: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.getDiscountType(isToken,type)
            ?.enqueue(object : Callback<DiscountTypeResponse?> {
                override fun onResponse(
                    call: Call<DiscountTypeResponse?>, response: Response<DiscountTypeResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            isDiscountType.postValue(response.body())
                        }
                    } else {
                        isDiscountType.postValue(null)
                    }
                }

                override fun onFailure(call: Call<DiscountTypeResponse?>, t: Throwable) {
                    isDiscountType.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val isDiscountTypeListLiveData: LiveData<DiscountTypeResponse?>
        get() = isDiscountType



    fun getissuedbookstaff(
        isToken: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.getissuedbookstaff(isToken)
            ?.enqueue(object : Callback<IssuedBooksResponse?> {
                override fun onResponse(
                    call: Call<IssuedBooksResponse?>, response: Response<IssuedBooksResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getissuedbookstaff.postValue(response.body())
                        }
                    } else {
                        getissuedbookstaff.postValue(null)
                    }
                }

                override fun onFailure(call: Call<IssuedBooksResponse?>, t: Throwable) {
                    getissuedbookstaff.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val getissuedbookstaffLiveData: LiveData<IssuedBooksResponse?>
        get() = getissuedbookstaff


    fun getissuedbookstudents(
        isToken: String,activity: Activity) {
        RestClient.Companion.apiInterfaces.getissuedbookstudents(isToken)
            ?.enqueue(object : Callback<StudentIssuedBooksResponse?> {
                override fun onResponse(
                    call: Call<StudentIssuedBooksResponse?>, response: Response<StudentIssuedBooksResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getissuedbookstudents.postValue(response.body())
                        }
                    } else {
                        getissuedbookstudents.postValue(null)
                    }
                }

                override fun onFailure(call: Call<StudentIssuedBooksResponse?>, t: Throwable) {
                    getissuedbookstudents.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val getissuedbookstudentsLiveData: LiveData<StudentIssuedBooksResponse?>
        get() = getissuedbookstudents



    fun gettransactionhistory(
        isToken: String,date_filter_type: String?, from_date: String?, to_date: String? ,activity: Activity) {
        RestClient.Companion.apiInterfaces.gettransactionhistory(isToken,date_filter_type,from_date,to_date)
            ?.enqueue(object : Callback<LibraryTransactionResponse?> {
                override fun onResponse(
                    call: Call<LibraryTransactionResponse?>, response: Response<LibraryTransactionResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            gettransactionhistory.postValue(response.body())
                        }
                    } else {
                        gettransactionhistory.postValue(null)
                    }
                }

                override fun onFailure(call: Call<LibraryTransactionResponse?>, t: Throwable) {
                    gettransactionhistory.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val gettransactionhistoryLiveData: LiveData<LibraryTransactionResponse?>
        get() = gettransactionhistory



    fun getfineamountreport(
        isToken: String,country_id: String ,activity: Activity) {
        RestClient.Companion.apiInterfaces.getfineamountreport(isToken,country_id)
            ?.enqueue(object : Callback<LibraryFineAmountResponse?> {
                override fun onResponse(
                    call: Call<LibraryFineAmountResponse?>, response: Response<LibraryFineAmountResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            getfineamountreport.postValue(response.body())
                        }
                    } else {
                        getfineamountreport.postValue(null)
                    }
                }

                override fun onFailure(call: Call<LibraryFineAmountResponse?>, t: Throwable) {
                    getfineamountreport.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val getfineamountreportLiveData: LiveData<LibraryFineAmountResponse?>
        get() = getfineamountreport


    fun libpaymentdetails(
        isToken: String,id: Int,activity: Activity) {
        RestClient.Companion.apiInterfaces.libpaymentdetails(isToken,id)
            ?.enqueue(object : Callback<PaymentDetailsResponse?> {
                override fun onResponse(
                    call: Call<PaymentDetailsResponse?>, response: Response<PaymentDetailsResponse?>
                ) {

                    if (response.code() == 200) {
                        if (response.body() != null) {
                            val status = response.body()!!.status
                            libpaymentdetails.postValue(response.body())
                        }
                    } else {
                        libpaymentdetails.postValue(null)
                    }
                }

                override fun onFailure(call: Call<PaymentDetailsResponse?>, t: Throwable) {
                    libpaymentdetails.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val libpaymentdetailsLiveData: LiveData<PaymentDetailsResponse?>
        get() = libpaymentdetails


    // ---------------- Student One View Report ----------------

    // Same rule as the other calls here: 200 with a body -> post body, anything else -> post null.
    private fun <T> enqueueOneView(call: Call<T?>?, target: MutableLiveData<T?>, tag: String) {
        call?.enqueue(object : Callback<T?> {
            override fun onResponse(call: Call<T?>, response: Response<T?>) {
                Log.d(tag, response.code().toString() + " - " + response.toString())
                if (response.code() == 200 && response.body() != null) {
                    target.postValue(response.body())
                } else {
                    target.postValue(null)
                }
            }

            override fun onFailure(call: Call<T?>, t: Throwable) {
                target.postValue(null)
                t.printStackTrace()
            }
        })
    }

    fun getOneViewProfile(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewProfile(isToken, studentId, academicYearId, isOlderDetails),
            oneViewProfile, "OneViewProfile"
        )
    }

    val oneViewProfileLiveData: LiveData<OneViewProfileResponse?>
        get() = oneViewProfile

    fun getOneViewAttendanceWellbeing(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewAttendanceWellbeing(
                isToken, studentId, academicYearId, isOlderDetails
            ),
            oneViewAttendanceWellbeing, "OneViewAttendance"
        )
    }

    val oneViewAttendanceWellbeingLiveData: LiveData<OneViewAttendanceWellbeingResponse?>
        get() = oneViewAttendanceWellbeing

    fun getOneViewCertificateExam(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewCertificateExam(
                isToken, studentId, academicYearId, isOlderDetails
            ),
            oneViewCertificateExam, "OneViewCertificateExam"
        )
    }

    val oneViewCertificateExamLiveData: LiveData<OneViewCertificateExamResponse?>
        get() = oneViewCertificateExam

    fun getOneViewFeeSummary(
        isToken: String, studentId: Int, academicYearId: Int,
        countryId: Int, feeCategoryId: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewFeeSummary(
                isToken, studentId, academicYearId, countryId, feeCategoryId
            ),
            oneViewFeeSummary, "OneViewFeeSummary"
        )
    }

    val oneViewFeeSummaryLiveData: LiveData<OneViewFeeSummaryResponse?>
        get() = oneViewFeeSummary

    // One View → Attendance screen
    fun getOneViewLeaveRequests(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewLeaveRequests(isToken, studentId, academicYearId, isOlderDetails),
            oneViewLeaveRequests, "OneViewLeaveRequests"
        )
    }

    val oneViewLeaveRequestsLiveData: LiveData<OneViewLeaveRequestsResponse?>
        get() = oneViewLeaveRequests

    fun getOneViewAttendancePercentage(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewAttendancePercentage(isToken, studentId, academicYearId, isOlderDetails),
            oneViewAttendancePercentage, "OneViewAttendancePercentage"
        )
    }

    val oneViewAttendancePercentageLiveData: LiveData<OneViewAttendancePercentageResponse?>
        get() = oneViewAttendancePercentage

    // One View → Transport screen
    fun getOneViewTransport(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, countryId: Int,
        activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewTransport(isToken, studentId, academicYearId, isOlderDetails, countryId),
            oneViewTransport, "OneViewTransport"
        )
    }

    val oneViewTransportLiveData: LiveData<OneViewTransportResponse?>
        get() = oneViewTransport

    // One View → Hostel screen
    fun getOneViewHostel(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, countryId: Int,
        activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewHostel(isToken, studentId, academicYearId, isOlderDetails, countryId),
            oneViewHostel, "OneViewHostel"
        )
    }

    val oneViewHostelLiveData: LiveData<OneViewHostelResponse?>
        get() = oneViewHostel

    // One View → Certificates screen
    fun getOneViewCertificates(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewCertificates(isToken, studentId, academicYearId, isOlderDetails),
            oneViewCertificates, "OneViewCertificates"
        )
    }

    val oneViewCertificatesLiveData: LiveData<OneViewCertificatesResponse?>
        get() = oneViewCertificates

    // One View → Well-being screen
    fun getOneViewAccomplishments(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewAccomplishments(isToken, studentId, academicYearId, isOlderDetails),
            oneViewAccomplishments, "OneViewAccomplishments"
        )
    }

    val oneViewAccomplishmentsLiveData: LiveData<OneViewAccomplishmentsResponse?>
        get() = oneViewAccomplishments

    fun getOneViewIncidents(
        isToken: String, studentId: Int, academicYearId: Int, isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewIncidents(isToken, studentId, academicYearId, isOlderDetails),
            oneViewIncidents, "OneViewIncidents"
        )
    }

    val oneViewIncidentsLiveData: LiveData<OneViewIncidentsResponse?>
        get() = oneViewIncidents

    // One View → Exam screens
    fun getOneViewExamAnalytics(isToken: String, studentId: Int, academicYearId: Int, activity: Activity) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewExamAnalytics(isToken, studentId, academicYearId),
            oneViewExamAnalytics, "OneViewExamAnalytics"
        )
    }

    val oneViewExamAnalyticsLiveData: LiveData<OneViewExamAnalyticsResponse?>
        get() = oneViewExamAnalytics

    // One View → Fee screen
    fun getOneViewFeeDetails(
        isToken: String, studentId: Int, academicYearId: Int, countryId: Int,
        feeCategoryId: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewFeeDetails(
                isToken, studentId, academicYearId, countryId, feeCategoryId
            ),
            oneViewFeeDetails, "OneViewFeeDetails"
        )
    }

    val oneViewFeeDetailsLiveData: LiveData<OneViewFeeDetailsResponse?>
        get() = oneViewFeeDetails

    fun getOneViewReceipts(
        isToken: String, studentId: Int, academicYearId: Int, countryId: Int, feeCategory: String?,
        isOlderDetails: String?, activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewReceipts(
                isToken, studentId, academicYearId, countryId, feeCategory, isOlderDetails
            ),
            oneViewReceipts, "OneViewReceipts"
        )
    }

    val oneViewReceiptsLiveData: LiveData<OneViewReceiptsResponse?>
        get() = oneViewReceipts

    fun getOneViewOnlinePayments(
        isToken: String, studentId: Int, academicYearId: Int, countryId: Int, isOlderDetails: String?,
        activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewOnlinePayments(
                isToken, studentId, academicYearId, countryId, isOlderDetails
            ),
            oneViewOnlinePayments, "OneViewOnlinePayments"
        )
    }

    val oneViewOnlinePaymentsLiveData: LiveData<OneViewOnlinePaymentsResponse?>
        get() = oneViewOnlinePayments

    fun getOneViewDiscounts(
        isToken: String, studentId: Int, academicYearId: Int, countryId: Int, isOlderDetails: String?,
        activity: Activity
    ) {
        enqueueOneView(
            RestClient.Companion.apiInterfaces.getOneViewDiscounts(
                isToken, studentId, academicYearId, countryId, isOlderDetails
            ),
            oneViewDiscounts, "OneViewDiscounts"
        )
    }

    val oneViewDiscountsLiveData: LiveData<OneViewDiscountsResponse?>
        get() = oneViewDiscounts



    // ---------------- Principal Request ----------------

    // 200 with a body -> post body, anything else -> post null (same rule as the other calls here)
    fun getPrincipalRequestList(
        isToken: String, requestType: String, status: String, monthId: Int, yearId: Int,
        activity: Activity
    ) {
        RestClient.Companion.apiInterfaces.getPrincipalRequestList(
            isToken, requestType, status, monthId, yearId
        )?.enqueue(object : Callback<PrincipalRequestResponse?> {
            override fun onResponse(
                call: Call<PrincipalRequestResponse?>, response: Response<PrincipalRequestResponse?>
            ) {
                Log.d("PrincipalRequestList", response.code().toString() + " - " + response.toString())
                if (response.code() == 200 && response.body() != null) {
                    principalRequestList.postValue(response.body())
                } else {
                    principalRequestList.postValue(null)
                }
            }

            override fun onFailure(call: Call<PrincipalRequestResponse?>, t: Throwable) {
                principalRequestList.postValue(null)
                t.printStackTrace()
            }
        })
    }

    val principalRequestListLiveData: LiveData<PrincipalRequestResponse?>
        get() = principalRequestList


    // ---------------- CC Settings ----------------

    // 200 with a body -> post body, anything else -> post null (same rule as the other calls here)
    fun updateCcSettings(isToken: String, jsonObject: JsonObject, activity: Activity) {
        RestClient.Companion.apiInterfaces.updateCcSettings(isToken, jsonObject)
            ?.enqueue(object : Callback<StatusMessageModel?> {
                override fun onResponse(
                    call: Call<StatusMessageModel?>, response: Response<StatusMessageModel?>
                ) {
                    Log.d("UpdateCcSettings", response.code().toString() + " - " + response.toString())
                    if (response.code() == 200 && response.body() != null) {
                        updateCcSettings.postValue(response.body())
                    } else {
                        updateCcSettings.postValue(null)
                    }
                }

                override fun onFailure(call: Call<StatusMessageModel?>, t: Throwable) {
                    updateCcSettings.postValue(null)
                    t.printStackTrace()
                }
            })
    }

    val updateCcSettingsLiveData: LiveData<StatusMessageModel?>
        get() = updateCcSettings

}
