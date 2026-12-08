package com.example.aircraftwarandroid

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.TextView

class RecordAdapter(context: Context) : BaseAdapter() {
    private val myHelper = MyDBHelper.getInstance(context.applicationContext, 2)
    private var records: List<UserInfo> = emptyList()

    fun getData() {
        records = myHelper.queryRecords()
        notifyDataSetChanged()
    }

    fun write(name: String, score: Int) {
        myHelper.insertRecord(name, score)
    }

    override fun getCount(): Int = records.size

    override fun getItem(position: Int): UserInfo = records[position]

    override fun getItemId(position: Int): Long = getItem(position).userid.toLong()

    override fun hasStableIds(): Boolean = true

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
        val row = convertView ?: LayoutInflater.from(parent.context)
            .inflate(R.layout.item_record, parent, false)
        val record = getItem(position)
        row.findViewById<TextView>(R.id.record_name).text = record.name
        row.findViewById<TextView>(R.id.record_score).text = record.score.toString()
        return row
    }
}
