package com.example.mymedicinecabinet.ui

import android.content.Context
import android.widget.LinearLayout
import android.widget.Toast
import com.example.mymedicinecabinet.data.ConditionEntity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout

object ConditionEditor {
    fun show(context: Context, viewModel: MedicineViewModel, condition: ConditionEntity? = null) {
        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val horizontal = (20 * resources.displayMetrics.density).toInt()
            setPadding(horizontal, 10, horizontal, 0)
        }
        val nameLayout = TextInputLayout(context).apply { hint = "Название состояния" }
        val name = TextInputEditText(context).apply {
            setSingleLine(true)
            setText(condition?.name.orEmpty())
        }
        nameLayout.addView(name)
        column.addView(nameLayout)
        val noteLayout = TextInputLayout(context).apply { hint = "Заметка (необязательно)" }
        val note = TextInputEditText(context).apply { setText(condition?.note.orEmpty()) }
        noteLayout.addView(note)
        column.addView(noteLayout)
        val dialog = MaterialAlertDialogBuilder(context)
            .setTitle(if (condition == null) "Новое состояние" else "Изменить состояние")
            .setView(column)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val error = viewModel.saveCondition(condition?.id ?: 0L, name.text?.toString().orEmpty(), note.text?.toString().orEmpty())
                if (error == null) dialog.dismiss() else {
                    nameLayout.error = error
                    Toast.makeText(context, error, Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()
    }
}
