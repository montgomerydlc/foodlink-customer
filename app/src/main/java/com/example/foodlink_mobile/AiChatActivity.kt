package com.example.foodlink_mobile

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodlink_mobile.adapter.ChatAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.*
import com.example.foodlink_mobile.databinding.ActivityAiChatBinding
import com.example.foodlink_mobile.utils.SessionManager
import io.noties.markwon.Markwon
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AiChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAiChatBinding
    private lateinit var adapter: ChatAdapter
    private val messages = mutableListOf<ChatMessage>()
    private val chatHistory = mutableListOf<ChatHistoryItem>()
    private lateinit var sessionManager: SessionManager
    private lateinit var markwon: Markwon

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAiChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        markwon = Markwon.create(this)

        setupRecyclerView()
        setupListeners()

        // Welcome message from AI
        addAiMessage("Halo! Saya FoodLink AI. Ada yang bisa saya bantu terkait pesanan atau informasi aplikasi?")
    }

    private fun setupRecyclerView() {
        adapter = ChatAdapter(messages, markwon)
        binding.rvChat.layoutManager = LinearLayoutManager(this)
        binding.rvChat.adapter = adapter
    }

    private fun setupListeners() {
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnSend.setOnClickListener {
            val text = binding.etMessage.text.toString().trim()
            if (text.isNotEmpty()) {
                sendMessage(text)
            }
        }
    }

    private fun sendMessage(text: String) {
        // 1. Add User Message to UI
        val userMsg = ChatMessage("user", text)
        messages.add(userMsg)
        adapter.notifyItemInserted(messages.size - 1)
        binding.rvChat.scrollToPosition(messages.size - 1)
        binding.etMessage.text.clear()

        // 2. Show Typing Indicator
        binding.typingIndicator.visibility = View.VISIBLE

        // 3. Prepare Request
        val token = sessionManager.getToken() ?: ""
        val request = ChatRequest(text, chatHistory)

        // 4. API Call
        ApiClient.instance.chatWithAi("Bearer $token", request).enqueue(object : Callback<ChatResponse> {
            override fun onResponse(call: Call<ChatResponse>, response: Response<ChatResponse>) {
                binding.typingIndicator.visibility = View.GONE
                if (response.isSuccessful && response.body()?.success == true) {
                    val reply = response.body()?.reply ?: "Maaf, saya tidak bisa merespon saat ini."
                    
                    // Add to History
                    chatHistory.add(ChatHistoryItem("user", text))
                    chatHistory.add(ChatHistoryItem("assistant", reply))
                    
                    // Add to UI
                    addAiMessage(reply)
                } else {
                    Toast.makeText(this@AiChatActivity, "Gagal mendapatkan respon AI", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<ChatResponse>, t: Throwable) {
                binding.typingIndicator.visibility = View.GONE
                Toast.makeText(this@AiChatActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun addAiMessage(text: String) {
        val aiMsg = ChatMessage("assistant", text)
        messages.add(aiMsg)
        adapter.notifyItemInserted(messages.size - 1)
        binding.rvChat.scrollToPosition(messages.size - 1)
    }
}