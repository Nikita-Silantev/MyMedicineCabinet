package com.example.mymedicinecabinet.ui

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.Season
import com.example.mymedicinecabinet.domain.SeasonalCatalog
import com.example.mymedicinecabinet.domain.isAvailable
import com.example.mymedicinecabinet.domain.matches
import com.example.mymedicinecabinet.domain.personalReadiness
import com.google.android.material.button.MaterialButton

class ReadinessFragment : Fragment(R.layout.fragment_readiness) {
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<MaterialButton>(R.id.readiness_back).setOnClickListener {
            (requireActivity() as MainActivity).closeForm()
        }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view) }
        viewModel.conditions.observe(viewLifecycleOwner) { render(view) }
    }

    override fun onResume() {
        super.onResume()
        view?.let { render(it) }
    }

    private fun render(view: View) {
        val medicines = viewModel.medicines.value.orEmpty()
        val season = Season.current()
        val today = DayNumbers.today()
        val catalog = SeasonalCatalog.items(season)
        val ready = catalog.count { item -> medicines.any { it.conditionId == null && it.matches(item) && isAvailable(it, today) } }
        val missing = catalog.filter { item -> medicines.none { it.conditionId == null && it.matches(item) && isAvailable(it, today) } }
        view.findViewById<TextView>(R.id.season_readiness_title).text = "Сезон: ${season.title.lowercase()}"
        view.findViewById<TextView>(R.id.season_readiness_value).text = "${ready * 100 / catalog.size}%"
        view.findViewById<ProgressBar>(R.id.season_readiness_bar).progress = ready * 100 / catalog.size
        view.findViewById<TextView>(R.id.season_readiness_details).text =
            "Есть $ready из ${catalog.size} позиций" +
                if (missing.isEmpty()) ". Все позиции в наличии." else "\nПроверьте: ${missing.joinToString { it.name }}."

        val personal = personalReadiness(viewModel.conditions.value.orEmpty(), medicines, today)
        view.findViewById<TextView>(R.id.personal_readiness_value).text =
            if (personal.total == 0) "Нет данных" else "${personal.ready * 100 / personal.total}%"
        view.findViewById<ProgressBar>(R.id.personal_readiness_bar).progress =
            if (personal.total == 0) 0 else personal.ready * 100 / personal.total
        val details = mutableListOf<String>()
        if (personal.total == 0) details += "Добавьте препараты к своим состояниям, чтобы увидеть оценку."
        else details += "В наличии ${personal.ready} из ${personal.total} внесённых препаратов."
        personal.missing.forEach { details += "${it.condition}: ${it.medicine} — нет пригодного запаса" }
        personal.unconfiguredConditions.forEach { details += "$it: препараты ещё не добавлены" }
        view.findViewById<TextView>(R.id.personal_readiness_details).text = details.joinToString("\n")
    }
}
