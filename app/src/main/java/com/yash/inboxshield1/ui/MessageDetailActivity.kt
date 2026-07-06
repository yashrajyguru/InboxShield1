package com.yash.inboxshield1.ui

import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.text.SpannableString
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.ClickableSpan
import android.view.View
import android.content.Intent
import java.util.regex.Pattern
import com.yash.inboxshield1.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MessageDetailActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_message_detail)

        // Bind Views
        val txtReason = findViewById<TextView>(R.id.txtReason)
        val txtStatusTitle = findViewById<TextView>(R.id.txtStatusTitle)
        val txtTimestamp = findViewById<TextView>(R.id.txtTimestamp)
        val txtSender = findViewById<TextView>(R.id.txtSender)
        val txtBody = findViewById<TextView>(R.id.txtBody)
        val statusContainer = findViewById<LinearLayout>(R.id.statusContainer)
        val imgStatusIcon = findViewById<ImageView>(R.id.imgStatusIcon)
        val btnBack = findViewById<ImageView>(R.id.btnBack)

        // Get Data from Intent
        val sender = intent.getStringExtra("SENDER") ?: "Unknown"
        val body = intent.getStringExtra("BODY") ?: ""
        val isFraud = intent.getBooleanExtra("IS_FRAUD", false)
        val reason = intent.getStringExtra("REASON") ?: "Unknown Analysis"
        val timestamp = intent.getLongExtra("TIMESTAMP", System.currentTimeMillis())
        val smsc = intent.getStringExtra("SMSC") ?: "Unknown"
        val hash = intent.getStringExtra("HASH") ?: "Not Verified"

        // Populate Views
        txtSender.text = "Sender: $sender"
        
        // Make URLs clickable and route to default browser
        val spannableBody = SpannableString(body)
        val urlPattern = Pattern.compile("(http|https)://[\\w\\-_]+(\\.[\\w\\-_]+)+([\\w\\-.,@?^=%&:/~+#]*[\\w\\-@?^=%&/~+#])?")
        val matcher = urlPattern.matcher(body)
        while (matcher.find()) {
            val url = matcher.group()
            val clickableSpan = object : ClickableSpan() {
                override fun onClick(widget: View) {
                    val browserIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
                    startActivity(browserIntent)
                }
            }
            spannableBody.setSpan(clickableSpan, matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        txtBody.text = spannableBody
        txtBody.movementMethod = LinkMovementMethod.getInstance()
        txtReason.text = reason
        txtTimestamp.text = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(timestamp))
        
        // Forensic Views
        val txtSMSC = findViewById<TextView>(R.id.txtSMSC)
        val txtHash = findViewById<TextView>(R.id.txtHash)
        val txtExtractedIOCs = findViewById<TextView>(R.id.txtExtractedIOCs)
        val btnExportReport = findViewById<android.widget.Button>(R.id.btnExportReport)

        txtSMSC.text = "SMSC Tracker: $smsc"
        txtHash.text = "SHA-256: $hash"
        
        val extractedIoCs = extractIoCs(body)
        if (extractedIoCs.isNotEmpty()) {
            txtExtractedIOCs.text = "IOCs Extracted:\n" + extractedIoCs.joinToString("\n")
        } else {
            txtExtractedIOCs.text = "IOCs Extracted: None detected"
            txtExtractedIOCs.setTextColor(android.graphics.Color.parseColor("#888888"))
        }

        btnExportReport.setOnClickListener {
            val report = """
                ==== DIGITAL FORENSIC EVIDENCE REPORT ====
                DATE: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.getDefault()).format(Date(timestamp))}
                TIMESTAMP (MS): $timestamp
                SENDER (ORIGINATING ADDR): $sender
                SMSC (SERVICE CENTER): $smsc
                THREAT PREDICTION: ${if(isFraud) "HIGH RISK" else "SAFE"} ($reason)
                ------------------------------------------
                RAW PAYLOAD:
                $body
                ------------------------------------------
                EXTRACTED INFRASTRUCTURE:
                ${if(extractedIoCs.isEmpty()) "None" else extractedIoCs.joinToString("\n")}
                ------------------------------------------
                EVIDENCE INTEGRITY HASH (SHA-256):
                $hash
                ==========================================
            """.trimIndent()
            
            val sendIntent = android.content.Intent().apply {
                action = android.content.Intent.ACTION_SEND
                putExtra(android.content.Intent.EXTRA_TEXT, report)
                type = "text/plain"
            }
            startActivity(android.content.Intent.createChooser(sendIntent, "Export Forensic Report"))
        }

        // Set Status Style (Red for Fraud, Green for Safe)
        if (isFraud) {
            statusContainer.setBackgroundColor(getColor(R.color.alert_red_translucent)) // Make sure color exists or use hex
            // Just usage standard colors if not defined
            statusContainer.setBackgroundColor(android.graphics.Color.parseColor("#DDFF4444")) 
            txtStatusTitle.text = "HIGH RISK DETECTED"
            // Use existing or fallback icon
            // imgStatusIcon.setImageResource(R.drawable.ic_alert) // Assume existing
        } else {
            statusContainer.setBackgroundColor(android.graphics.Color.parseColor("#DD44FF44"))
            txtStatusTitle.text = "SAFE MESSAGE"
            txtStatusTitle.text = "SAFE MESSAGE"
            txtReason.text = "Passed all security checks.\nReason: $reason"
            txtReason.setTextColor(android.graphics.Color.parseColor("#88FF88"))
             // imgStatusIcon.setImageResource(R.drawable.ic_check) // Or similar
        }

        btnBack.setOnClickListener {
            finish()
        }
    }

    private fun extractIoCs(body: String): List<String> {
        val iocs = mutableListOf<String>()
        // Simple Regex for IPs
        val ipRegex = """\b(?:\d{1,3}\.){3}\d{1,3}\b""".toRegex()
        val ipMatches = ipRegex.findAll(body)
        for (match in ipMatches) {
            val ip = match.value.replace(".", "[.]")
            iocs.add("[IP Addr] $ip")
        }
        
        // Android utility for URLs
        val matcher = android.util.Patterns.WEB_URL.matcher(body)
        while (matcher.find()) {
            var url = matcher.group()
            // Only capture if it isn't just an IP so we don't duplicate
            if (!url.matches("""(?:\d{1,3}\.){3}\d{1,3}""".toRegex())) {
                url = url.replace("http://", "hxxp[://]")
                         .replace("https://", "hxxps[://]")
                         .replace(".", "[.]")
                iocs.add("[URL/Domain] $url")
            }
        }
        return iocs
    }
}
