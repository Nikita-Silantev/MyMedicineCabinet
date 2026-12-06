package com.example.mymedicinecabinet.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.MedicineStatus
import com.example.mymedicinecabinet.domain.Season
import com.example.mymedicinecabinet.domain.SeasonalCatalog
import com.example.mymedicinecabinet.domain.isAvailable
import com.example.mymedicinecabinet.domain.matches
import com.example.mymedicinecabinet.domain.packageCount
import com.example.mymedicinecabinet.domain.statusOf
import com.example.mymedicinecabinet.domain.summarize
import com.google.android.material.button.MaterialButton

class HomeFragment : Fragment(R.layout.fragment_home) {
    private val viewModel: MedicineViewModel by activityViewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.findViewById<MaterialButton>(R.id.open_readiness).setOnClickListener {
            (requireActivity() as MainActivity).openReadiness()
        }
        viewModel.medicines.observe(viewLifecycleOwner) { render(view, it) }
    }

    override fun onResume() {
        super.onResume()
        view?.let { screen -> viewModel.medicines.value?.let { render(screen, it) } }
    }

    private fun render(view: View, medicines: List<MedicineEntity>) {
        val season = Season.current()
        val today = DayNumbers.today()
        val summary = summarize(medicines, season, today)
        view.findViewById<TextView>(R.id.season_title).text = "Сейчас ${season.title.lowercase()}"
        view.findViewById<TextView>(R.id.stock_count).text = "${packageCount(summary.total)} в аптечке"
        view.findViewById<TextView>(R.id.stock_alerts).text =
            "Скоро срок: ${summary.expiringSoon}  •  Просрочено: ${summary.expired}  •  Пусто: ${summary.empty}"
        view.findViewById<TextView>(R.id.season_progress).text =
            "Есть ${summary.seasonReady} из ${summary.seasonTotal} средств"

        val list = view.findViewById<LinearLayout>(R.id.recommendation_list)
        list.removeAllViews()
        SeasonalCatalog.items(season).forEach { item ->
            val match = medicines.firstOrNull { it.conditionId == null && it.matches(item) && isAvailable(it, today) }
            val old = medicines.firstOrNull { it.conditionId == null && it.matches(item) }
            val card = LayoutInflater.from(requireContext()).inflate(R.layout.item_recommendation, list, false)
            card.findViewById<TextView>(R.id.recommendation_name).text = item.name
            card.findViewById<TextView>(R.id.recommendation_status).text = when {
                match != null && statusOf(match, today) == MedicineStatus.EXPIRING_SOON ->
                    "Есть, но срок скоро истечёт"
                match != null -> "Есть в аптечке до ${DayNumbers.format(match.expiryDay)}"
                old != null && old.quantity == 0 -> "Запас закончился"
                old != null -> "Срок истёк"
                else -> "Не добавлено"
            }
            card.findViewById<MaterialButton>(R.id.recommendation_action).apply {
                text = if (match != null) "Открыть" else "Добавить"
                setOnClickListener {
                    if (match != null) (requireActivity() as MainActivity).openForm(id = match.id)
                    else (requireActivity() as MainActivity).openForm(name = item.name, catalogKey = item.key)
                }
            }
            list.addView(card)
        }
    }
}
