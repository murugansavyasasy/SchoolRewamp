package com.vs.schoolmessenger.Parent.PTM.Adapter

import android.content.Context
import com.vs.schoolmessenger.Parent.PTM.DataClass.SubjectData
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

class SubjectListWithClassTeacherAdapter(context: Context, items: List<SubjectData>?) :
    ScSpinnerAdapter<SubjectData>(context, items, label = { it.name })
