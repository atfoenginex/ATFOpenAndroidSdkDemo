package com.atfo.ad.demo.view

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import com.atfo.ad.demo.BuildConfig
import com.atfo.ad.demo.databinding.ViewConsoleBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ConsoleView(context: Context, attrs: AttributeSet) : FrameLayout(context, attrs) {
    private val binding = ViewConsoleBinding.inflate(LayoutInflater.from(context), this)
    private val clock = SimpleDateFormat("HH:mm:ss.SSS", Locale.ROOT)
    private val lines = ArrayDeque<String>()

    init {
        binding.clear.setOnClickListener {
            lines.clear()
            binding.log.text = ""
        }
    }

    fun log(message: String, time: Long = System.currentTimeMillis()) {
        val line = redact(message, BuildConfig.ATFO_SECRET)
        post {
            if (lines.size == 200) lines.removeFirst()
            lines.addLast("${clock.format(Date(time))}  $line")
            binding.log.text = lines.joinToString("\n")
            binding.scroll.post { binding.scroll.scrollTo(0, binding.log.bottom) }
        }
    }
}

internal fun redact(message: String, secret: String): String =
    if (secret.isEmpty()) message else message.replace(secret, "[已隐藏]")
