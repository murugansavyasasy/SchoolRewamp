package com.vs.schoolmessenger.Dashboard.School

import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant

/** Redesign: one duotone icon per dashboard menu id (school and parent home, frequently used row). */
object DashboardMenuIcons {
    fun iconFor(menuId: Int): Int = when (menuId) {
        Constant.M_COMMUNICATION -> R.drawable.ic_sc_ob_messages_duo_chip
        Constant.M_ATTACHMENTS -> R.drawable.ic_sc_paperclip_duo
        Constant.M_NOTICEBOARD -> R.drawable.ic_sc_megaphone_duo
        Constant.M_MESSAGES_FROM_MANAGEMENT -> R.drawable.ic_sc_tray_duo
        Constant.M_INTERACTION_WITH_STUDENT, Constant.M_INTERACTION_WITH_STAFF -> R.drawable.ic_sc_chats_circle_duo
        Constant.M_ATTENDANCE_MARKING, Constant.M_ATTENDANCE_REPORT -> R.drawable.ic_sc_calendar_check_duo
        Constant.M_ABSENTEES_REPORT -> R.drawable.ic_sc_user_minus_duo
        Constant.M_HOMEWORK -> R.drawable.ic_sc_notebook_duo
        Constant.M_ASSIGNMENT -> R.drawable.ic_sc_clipboard_text_duo
        Constant.M_LESSON_PLAN -> R.drawable.ic_sc_chalkboard_teacher_duo
        Constant.M_QUIZ_EXAM, Constant.M_EXAM, Constant.M_SCHEDULE_EXAM_TEST -> R.drawable.ic_sc_exam_duo
        Constant.M_LSRW -> R.drawable.ic_sc_lsrw_grid
        Constant.M_SCHOOL_STRENGTH -> R.drawable.ic_sc_users_three_duo
        Constant.M_SCHOOL_CLASS_EVENTS, Constant.M_PARENT_CLASS_EVENTS -> R.drawable.ic_sc_calendar_star_duo
        Constant.M_FINANCE -> R.drawable.ic_sc_chart_line_up_duo
        Constant.M_ONLINE_MEETING -> R.drawable.ic_sc_video_camera_duo
        Constant.M_DAILY_COLLECTION -> R.drawable.ic_sc_coins_duo
        Constant.M_STUDENT_REPORT -> R.drawable.ic_sc_chart_bar_duo
        Constant.M_STUDENTDATE -> R.drawable.ic_sc_identification_card_duo
        Constant.M_FEEDBACK -> R.drawable.ic_sc_chat_centered_text_duo
        Constant.M_VERY_IMPORTANT_INFO -> R.drawable.ic_sc_warning_circle_duo
        Constant.M_MARK_YOUR_ATTENDANCE -> R.drawable.ic_sc_map_pin_area_duo
        Constant.M_STAFF_WISE_ATTENDANCE_REPORT -> R.drawable.ic_sc_user_list_duo
        Constant.M_LEAVE_REQUEST, Constant.M_PARENT_LEAVE_REQUEST -> R.drawable.ic_sc_calendar_x_duo
        Constant.M_PTM -> R.drawable.ic_sc_handshake_duo
        Constant.M_FEE_PENDING_REPORT -> R.drawable.ic_sc_receipt_duo
        Constant.M_FEE_DETAILS -> R.drawable.ic_sc_wallet_duo
        Constant.M_SCHOOL_NEEDS -> R.drawable.ic_sc_package_duo
        Constant.M_ONLINE_TEXT_BOOK -> R.drawable.ic_sc_book_open_duo
        Constant.M_UPLOAD_MARKS -> R.drawable.ic_sc_file_arrow_up_duo
        Constant.M_COUPON_PACKET -> R.drawable.ic_sc_ticket_duo
        Constant.M_STAFF_LEAVE_REQUEST -> R.drawable.ic_sc_airplane_tilt_duo
        Constant.M_APPROVE_STAFF_LEAVE_REQUEST -> R.drawable.ic_sc_seal_check_duo
        Constant.M_HOSTEL -> R.drawable.ic_sc_bed_duo
        Constant.M_LIVE_BUS_TRACKING -> R.drawable.ic_sc_bus_duo
        Constant.M_CLASSTEST -> R.drawable.ic_sc_pencil_line_duo
        Constant.M_RAISECONCERN -> R.drawable.ic_sc_flag_duo
        Constant.M_PRINCIPAL_DISCOUNT -> R.drawable.ic_sc_percent_duo
        Constant.M_LIBRARY -> R.drawable.ic_sc_books_duo
        Constant.M_CERTIFICATE_REQUEST -> R.drawable.ic_sc_certificate_duo
        Constant.M_CLASS_TIME_TABLE -> R.drawable.ic_sc_table_duo
        Constant.M_EXAMREVIEW -> R.drawable.ic_sc_magnifying_glass_duo
        else -> R.drawable.ic_sc_squares_four_duo
    }

    /** The parent home has its own sign for these menus. */
    fun parentIconFor(menuId: Int): Int = when (menuId) {
        Constant.M_COMMUNICATION -> R.drawable.ic_sc_envelope_simple_duo
        Constant.M_NOTICEBOARD -> R.drawable.ic_sc_nb_megaphone_duo
        Constant.M_HOMEWORK -> R.drawable.ic_sc_note_pencil_duo
        Constant.M_QUIZ_EXAM -> R.drawable.ic_sc_question_duo
        Constant.M_LSRW -> R.drawable.ic_sc_headphones_duo
        else -> iconFor(menuId)
    }
}
