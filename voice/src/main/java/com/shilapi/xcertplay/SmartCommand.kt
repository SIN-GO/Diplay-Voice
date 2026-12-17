package com.shilapi.xcertplay

import android.app.Activity
import android.app.AlertDialog
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection

internal object SmartCommand {
    fun ask(activity: Activity, text: String, accept: (VoiceAction) -> Unit) {
        if (text.isBlank() || text.length > 160) {
            Toast.makeText(activity, "请输入 1 至 160 字的需求", Toast.LENGTH_SHORT).show()
            return
        }
        val panel = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
        fun field(label: String) = EditText(activity).apply {
            hint = label
            setSingleLine()
            panel.addView(this)
        }
        val endpoint = field("https://…/v1/chat/completions")
        val model = field("模型名称")
        val key = field("API 密钥（不保存）")
        key.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        key.isSaveEnabled = false
        AlertDialog.Builder(activity).setTitle("将这段文字发送给你指定的服务？")
            .setMessage(text).setView(panel).setNegativeButton("取消", null)
            .setPositiveButton("发送") { _, _ ->
                val address = endpoint.text.toString()
                val token = key.text.toString()
                val name = model.text.toString()
                Thread {
                    val result = runCatching { request(address, name, token, text) }.getOrNull()
                    activity.runOnUiThread {
                        if (!activity.hasWindowFocus() || activity.isFinishing || activity.isDestroyed)
                            return@runOnUiThread
                        if (result == null) Toast.makeText(activity, "未匹配指令或服务不可用", Toast.LENGTH_LONG).show()
                        else AlertDialog.Builder(activity).setTitle("确认执行「${result.phrases.first()}」？")
                            .setNegativeButton("取消", null)
                            .setPositiveButton("执行") { _, _ -> accept(result) }.show()
                    }
                }.start()
            }.show()
    }

    private fun request(address: String, model: String, token: String, text: String): VoiceAction? {
        val url = URL(address)
        require(url.protocol == "https" && url.userInfo == null && model.isNotBlank())
        val options = VoiceAction.entries.joinToString { it.name + "=" + it.phrases.first() }
        fun message(role: String, content: String) = JSONObject().put("role", role).put("content", content)
        val body = JSONObject().put("model", model).put("messages", JSONArray()
            .put(message("system", "只返回匹配的英文枚举名，否定、歧义或不匹配返回 NONE。$options"))
            .put(message("user", text)))
        val connection = url.openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 5000
            connection.readTimeout = 10000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            if (token.isNotBlank()) connection.setRequestProperty("Authorization", "Bearer $token")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            require(connection.responseCode == 200)
            val response = connection.inputStream.bufferedReader().use { reader -> buildString { val buffer = CharArray(2048); while (length < 65536) { val n = reader.read(buffer); if (n < 0) break; append(buffer, 0, n) } } }
            val command = JSONObject(response).getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content").trim()
            return VoiceAction.entries.firstOrNull { it.name == command }
        } finally { connection.disconnect() }
    }
}
