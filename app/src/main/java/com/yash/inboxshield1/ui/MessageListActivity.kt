package com.yash.inboxshield1.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.yash.inboxshield1.R
import com.yash.inboxshield1.data.MessageLog
import com.yash.inboxshield1.data.MessageRepository

class MessageListActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_message_list)

        val listType = intent.getStringExtra("TYPE") ?: "ALL"
        val title = findViewById<TextView>(R.id.pageTitle)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        val btnFilter = findViewById<android.widget.Button>(R.id.btnFilterDate)
        val textRange = findViewById<TextView>(R.id.textDateRange)

        val fullData = when(listType) {
            "FRAUD" -> {
                title.text = "Possible E-Fraud or Harmful Messages"
                MessageRepository.getFraudMessages()
            }
            "SAFE" -> {
                title.text = "Safe Inbox (Last 30)"
                MessageRepository.getSafeMessages()
            }
            else -> MessageRepository.getAllMessages()
        }
        
        // Keep a copy of current filtered list
        var currentData = fullData

        recyclerView.layoutManager = LinearLayoutManager(this)
        val adapter = MessageAdapter(currentData)
        recyclerView.adapter = adapter
        
        btnFilter.setOnClickListener {
            val datePicker = com.google.android.material.datepicker.MaterialDatePicker.Builder.dateRangePicker()
                .setTitleText("Select Date Range")
                .setSelection(
                    androidx.core.util.Pair(
                        com.google.android.material.datepicker.MaterialDatePicker.thisMonthInUtcMilliseconds(),
                        com.google.android.material.datepicker.MaterialDatePicker.todayInUtcMilliseconds()
                    )
                )
                .build()
                
            datePicker.addOnPositiveButtonClickListener { selection ->
                val startDate = selection.first
                val endDate = selection.second
                
                if (startDate != null && endDate != null) {
                    val sdf = java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault())
                    textRange.text = "${sdf.format(java.util.Date(startDate))} - ${sdf.format(java.util.Date(endDate))}"
                    
                    // Filter Logic
                    // Note: Materials DatePicker returns UTC MS. Our messages use System.currentTimeMillis() (Local).
                    // Comparison should be roughly fine if we ignore exact timezone offsets for now, 
                    // or we convert. For simplicity, we check if msg.timestamp is in range.
                    
                    val filtered = fullData.filter { msg ->
                        msg.timestamp in startDate..endDate + 86400000 // Add 1 day to include the end date fully
                    }
                    
                    (recyclerView.adapter as? MessageAdapter)?.updateList(filtered)
                    
                    if (filtered.isEmpty()) {
                        android.widget.Toast.makeText(this, "No messages found in range", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            }
            
            datePicker.show(supportFragmentManager, "DATE_PICKER")
        }
    }

    class MessageAdapter(private var messages: List<MessageLog>) : RecyclerView.Adapter<MessageAdapter.ViewHolder>() {
        
        fun updateList(newMessages: List<MessageLog>) {
            messages = newMessages
            notifyDataSetChanged()
        }

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val icon: ImageView = view.findViewById(R.id.iconType)
            val sender: TextView = view.findViewById(R.id.textSender)
            val date: TextView = view.findViewById(R.id.textDate)
            val body: TextView = view.findViewById(R.id.textBody)
            val integrity: TextView = view.findViewById(R.id.textIntegrity)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val msg = messages[position]
            holder.sender.text = msg.sender
            holder.body.text = msg.body
            holder.date.text = msg.getFormattedDate()
            
            if (msg.integrityHash.isNotEmpty()) {
                val computedHash = msg.generateHash()
                if (computedHash == msg.integrityHash) {
                    holder.integrity.visibility = View.VISIBLE
                    holder.integrity.text = "✔ Integrity Verified"
                    holder.integrity.setTextColor(android.graphics.Color.parseColor("#44FF44"))
                } else {
                    holder.integrity.visibility = View.VISIBLE
                    holder.integrity.text = "✖ Warning: Tampered"
                    holder.integrity.setTextColor(android.graphics.Color.parseColor("#FF4444"))
                }
            } else {
                holder.integrity.visibility = View.GONE
            }

            if (msg.isFraud) {
                holder.icon.setColorFilter(holder.itemView.context.getColor(R.color.alert_red))
            } else {
                holder.icon.setColorFilter(holder.itemView.context.getColor(R.color.safe_green))
            }
            
            // Handle Click -> Open Detail View
            holder.itemView.setOnClickListener {
                val intent = android.content.Intent(holder.itemView.context, MessageDetailActivity::class.java).apply {
                    putExtra("SENDER", msg.sender)
                    putExtra("BODY", msg.body)
                    putExtra("IS_FRAUD", msg.isFraud)
                    putExtra("REASON", msg.reason)
                    putExtra("TIMESTAMP", msg.timestamp)
                    putExtra("SMSC", msg.smsc)
                    putExtra("HASH", msg.integrityHash)
                }
                holder.itemView.context.startActivity(intent)
            }
        }

        override fun getItemCount() = messages.size
    }
}
