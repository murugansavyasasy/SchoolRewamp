package com.vs.schoolmessenger.School.ClassTest

import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.PTM.DataClass.StandardSection
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.databinding.LayoutYearRowBinding

/**
 * The year of the class test pages. [onPicked] is called at once with the current year, the first of the list that
 * was loaded with the school, and again for each other pick. False: there is no year.
 */
fun LayoutYearRowBinding.pickYear(onPicked: (AcademicYear) -> Unit): Boolean {
    val years = Constant.isAcademicYearList.orEmpty()
    var picked = years.firstOrNull() ?: return false

    fun pick(year: AcademicYear) {
        picked = year
        lblYear.text = year.year
        Constant.isUploadMarksSelectedAcademicID = year.id.toString()
        onPicked(year)
    }
    root.stackOnLargeText()
    lblYear.setOnClickListener {
        ScDropdown.show(it, years.map(AcademicYear::year), years.indexOf(picked)) { index -> pick(years[index]) }
    }
    pick(picked)
    return true
}

/** Each section with its standard, in the order of the API. */
fun List<Standard>.toStandardSections(): List<StandardSection> = flatMap { standard ->
    // Gson leaves the list null when the API does not send it
    (standard.sections as List<Section>?).orEmpty().map { section ->
        StandardSection(
            standardId = standard.id.toString(), standardName = standard.name,
            sectionId = section.id.toString(), sectionName = section.name
        )
    }
}
