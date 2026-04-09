package com.autocall.answer

import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.autocall.answer.data.PreferenceManager
import com.autocall.answer.databinding.ActivityWhitelistBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class WhitelistActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWhitelistBinding
    private lateinit var preferenceManager: PreferenceManager
    private val whitelistItems = mutableListOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWhitelistBinding.inflate(layoutInflater)
        setContentView(binding.getRoot())
        
        preferenceManager = PreferenceManager.getInstance(this)
        
        setupViews()
        loadWhitelist()
    }

    private fun setupViews() {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "白名单管理"

        binding.fabAdd.setOnClickListener {
            showAddDialog()
        }
        
        binding.switchAnswerUnknown.setOnCheckedChangeListener { _, isChecked ->
            preferenceManager.setAnswerUnknownContacts(isChecked)
        }
        
        binding.switchAnswerUnknown.isChecked = preferenceManager.isAnswerUnknownContacts()
    }

    private fun loadWhitelist() {
        whitelistItems.clear()
        whitelistItems.addAll(preferenceManager.getWhitelist())
        updateList()
    }

    private fun updateList() {
        val adapter = WhitelistAdapter(
            whitelistItems,
            onDelete = { position ->
                showDeleteDialog(position)
            }
        )
        binding.recyclerView.adapter = adapter
        
        binding.textEmpty.visibility = 
            if (whitelistItems.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun showAddDialog() {
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_TEXT
        input.hint = "请输入联系人姓名"

        MaterialAlertDialogBuilder(this)
            .setTitle("添加联系人")
            .setView(input)
            .setPositiveButton("添加") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) {
                    preferenceManager.addToWhitelist(name)
                    loadWhitelist()
                }
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showDeleteDialog(position: Int) {
        MaterialAlertDialogBuilder(this)
            .setTitle("删除联系人")
            .setMessage("确定要从白名单中删除 ${whitelistItems[position]} 吗?")
            .setPositiveButton("删除") { _, _ ->
                preferenceManager.removeFromWhitelist(whitelistItems[position])
                loadWhitelist()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}