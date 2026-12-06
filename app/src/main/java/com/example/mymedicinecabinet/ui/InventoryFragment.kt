package com.example.mymedicinecabinet.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.domain.InventoryFilter
import com.example.mymedicinecabinet.domain.InventorySort
import com.example.mymedicinecabinet.domain.MedicineTag
import com.example.mymedicinecabinet.domain.packageCount
import com.example.mymedicinecabinet.domain.queryMedicines
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText

class InventoryFragment : Fragment(R.layout.fragment_inventory) {
    private val viewModel: MedicineViewModel by activityViewModels()
    private var search = ""
    private var tag: MedicineTag? = null
    private var filter = InventoryFilter.ALL
    private var sort = InventorySort.EXPIRY

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        savedInstanceState?.let {
            search = it.getString("search").orEmpty()
            tag = it.getString("tag")?.let(MedicineTag::from)
            filter = runCatching { InventoryFilter.valueOf(it.getString("filter").orEmpty()) }.getOrDefault(InventoryFilter.ALL)
            sort = runCatching { InventorySort.valueOf(it.getString("sort").orEmpty()) }.getOrDefault(InventorySort.EXPIRY)
        }
        view.findViewById<MaterialButton>(R.id.add_medicine).setOnClickListener {
            (requireActivity() as MainActivity).openForm()
        }
        view.findViewById<TextInputEditText>(R.id.inventory_search).apply {
            setText(search)
            doAfterTextChanged { search = it?.toString().orEmpty(); render(view) }
        }
        view.findViewById<MaterialButton>(R.id.inventory_tag).setOnClickListener {
            val choices = listOf("Все метки") + MedicineTag.entries.map { it.title }
            MaterialAlertDialogBuilder(requireContext()).setTitle("Цветовая метка")
                .setSingleChoiceItems(choices.toTypedArray(), tag?.ordinal?.plus(1) ?: 0) { dialog, index ->
                    tag = if (index == 0) null else MedicineTag.entries[index - 1]
                    dialog.dismiss()
                    render(view)
                }.setNegativeButton("Отмена", null).show()
        }
        view.findViewById<MaterialButton>(R.id.inventory_filter).setOnClickListener {
            val choices = InventoryFilter.entries
            MaterialAlertDialogBuilder(requireContext()).setTitle("Показать препараты")
                .setSingleChoiceItems(choices.map { it.title }.toTypedArray(), filter.ordinal) { dialog, index ->
                    filter = choices[index]
                    dialog.dismiss()
                    render(view)
                }.setNegativeButton("Отмена", null).show()
        }
        view.findViewById<MaterialButton>(R.id.inventory_sort).setOnClickListener {
            val choices = InventorySort.entries
            MaterialAlertDialogBuilder(requireContext()).setTitle("Сортировать")
                .setSingleChoiceItems(choices.map { it.title }.toTypedArray(), sort.ordinal) { dialog, index ->
                    sort = choices[index]
                    dialog.dismiss()
                    render(view)
                }.setNegativeButton("Отмена", null).show()
        }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view) }
        viewModel.conditions.observe(viewLifecycleOwner) { render(view) }
        viewModel.plannedDoses.observe(viewLifecycleOwner) { render(view) }
    }

    override fun onResume() {
        super.onResume()
        view?.let { render(it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("search", search)
        outState.putString("tag", tag?.name)
        outState.putString("filter", filter.name)
        outState.putString("sort", sort.name)
        super.onSaveInstanceState(outState)
    }

    private fun render(view: View) {
        val all = viewModel.medicines.value.orEmpty()
        val medicines = queryMedicines(all, search, tag, filter, sort)
        view.findViewById<MaterialButton>(R.id.inventory_tag).text = "Метка: ${tag?.title ?: "все"}"
        view.findViewById<MaterialButton>(R.id.inventory_filter).text = "Показать: ${filter.title}"
        view.findViewById<MaterialButton>(R.id.inventory_sort).text = "Сортировка: ${sort.title}"
        view.findViewById<TextView>(R.id.inventory_summary).text =
            "Найдено ${packageCount(medicines.size)} из ${all.size}"
        val list = view.findViewById<LinearLayout>(R.id.medicine_list)
        list.removeAllViews()
        if (medicines.isEmpty()) {
            list.addView(TextView(requireContext()).apply {
                text = if (all.isEmpty()) "Пока пусто. Добавьте первую упаковку и укажите её срок годности."
                    else "По вашему запросу ничего не найдено. Измените поиск или фильтры."
                textSize = 16f
                setTextColor(requireContext().getColor(R.color.text_muted))
                setPadding(0, 32, 0, 0)
            })
        }
        medicines.forEach { medicine ->
            MedicineCard.add(this, list, medicine,
                viewModel.conditions.value?.firstOrNull { it.id == medicine.conditionId },
                viewModel.plannedDoses.value.orEmpty(), viewModel)
        }
    }
}
