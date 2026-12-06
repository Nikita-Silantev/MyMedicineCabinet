package com.example.mymedicinecabinet.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.example.mymedicinecabinet.MainActivity
import com.example.mymedicinecabinet.R
import com.example.mymedicinecabinet.data.MedicineEntity
import com.example.mymedicinecabinet.data.MedicinePhotoStore
import com.example.mymedicinecabinet.domain.DayNumbers
import com.example.mymedicinecabinet.domain.MedicineTag
import com.example.mymedicinecabinet.domain.ScheduleMode
import com.example.mymedicinecabinet.domain.encodeTimes
import com.example.mymedicinecabinet.domain.formatTime
import com.example.mymedicinecabinet.domain.parseTimes
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import java.io.File
import java.util.Calendar

class MedicineFormFragment : Fragment(R.layout.fragment_medicine_form) {
    private val viewModel: MedicineViewModel by activityViewModels()
    private var expiryDay: Long? = null
    private var catalogKey: String? = null
    private var conditionId: Long? = null
    private var photoPath: String? = null
    private var originalPhotoPath: String? = null
    private var cameraFile: File? = null
    private var cameraUri: Uri? = null
    private var selectedMode = ScheduleMode.DAILY
    private var selectedTag = MedicineTag.YELLOW
    private val dailyTimes = mutableListOf(12 * 60)
    private var intervalDays = 2
    private var intervalStartDay = DayNumbers.today()
    private var intervalTime = 12 * 60
    private val customDates = mutableMapOf<Long, Int>()
    private var filled = false
    private var committed = false

    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val source = cameraUri
        if (success && source != null) importPhoto(source)
        cameraFile?.delete()
        cameraFile = null
        cameraUri = null
    }
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) importPhoto(uri)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val id = requireArguments().getLong(ARG_ID)
        catalogKey = requireArguments().getString(ARG_CATALOG_KEY)
        conditionId = requireArguments().getLong(ARG_CONDITION_ID).takeIf { it > 0 }
        val name = view.findViewById<TextInputEditText>(R.id.form_name)
        val quantity = view.findViewById<TextInputEditText>(R.id.form_quantity)
        val unit = view.findViewById<TextInputEditText>(R.id.form_unit)
        val note = view.findViewById<TextInputEditText>(R.id.form_note)
        val save = view.findViewById<MaterialButton>(R.id.form_save)
        val delete = view.findViewById<MaterialButton>(R.id.form_delete)
        val dateButton = view.findViewById<MaterialButton>(R.id.form_expiry)

        view.findViewById<MaterialButton>(R.id.form_back).setOnClickListener { discardAndClose() }
        view.findViewById<TextView>(R.id.form_title).text =
            if (id == 0L) "Добавить препарат" else "Изменить препарат"

        if (id == 0L) {
            name.setText(requireArguments().getString(ARG_NAME).orEmpty())
            quantity.setText("1")
            unit.setText("шт.")
        } else {
            save.isEnabled = false
            fun fillWhenReady() {
                if (!filled && viewModel.plannedDoses.value != null) {
                    viewModel.medicines.value?.firstOrNull { it.id == id }?.let { medicine ->
                    fill(view, medicine)
                    filled = true
                    save.isEnabled = true
                    }
                }
            }
            viewModel.medicines.observe(viewLifecycleOwner) { fillWhenReady() }
            viewModel.plannedDoses.observe(viewLifecycleOwner) { fillWhenReady() }
            delete.isVisible = true
            delete.setOnClickListener {
                viewModel.find(id)?.let { medicine ->
                    MaterialAlertDialogBuilder(requireContext())
                        .setTitle("Удалить упаковку?")
                        .setMessage("Запись и её план приёма исчезнут из аптечки.")
                        .setNegativeButton("Отмена", null)
                        .setPositiveButton("Удалить") { _, _ ->
                            cleanupUnsavedPhoto()
                            viewModel.delete(medicine)
                            close()
                        }.show()
                }
            }
        }

        savedInstanceState?.let { restore(it) }
        if (id != 0L && savedInstanceState != null) {
            filled = true
            save.isEnabled = true
        }
        renderPersonal(view)
        renderTags(view)
        dateButton.setOnClickListener {
            pickDay(expiryDay ?: DayNumbers.today()) { selected ->
                expiryDay = selected
                dateButton.text = "Годен до ${DayNumbers.format(selected)}"
            }
        }
        configurePersonalControls(view)

        save.setOnClickListener {
            val mode = if (conditionId == null) ScheduleMode.NONE else selectedMode
            val every = view.findViewById<TextInputEditText>(R.id.form_interval_days).text?.toString()?.toIntOrNull() ?: 0
            val error = viewModel.save(
                id = id,
                name = name.text?.toString().orEmpty(),
                quantityText = quantity.text?.toString().orEmpty(),
                unit = unit.text?.toString().orEmpty(),
                expiryDay = expiryDay,
                catalogKey = catalogKey,
                note = note.text?.toString().orEmpty(),
                conditionId = conditionId,
                photoPath = photoPath,
                scheduleMode = mode.name,
                intervalDays = if (mode == ScheduleMode.INTERVAL) every else 1,
                scheduleStartDay = if (mode == ScheduleMode.INTERVAL) intervalStartDay else DayNumbers.today(),
                scheduleTimes = when (mode) {
                    ScheduleMode.DAILY -> encodeTimes(dailyTimes)
                    ScheduleMode.INTERVAL -> encodeTimes(listOf(intervalTime))
                    else -> ""
                },
                customDates = if (mode == ScheduleMode.CUSTOM) customDates.toMap() else emptyMap(),
                tagColor = selectedTag.name,
            )
            if (error == null) {
                committed = true
                close()
                if (conditionId != null) (requireActivity() as MainActivity).askForExactReminders()
            } else view.findViewById<TextView>(R.id.form_error).apply {
                text = error
                isVisible = true
            }
        }
    }

    private fun renderTags(view: View) {
        val group = view.findViewById<ChipGroup>(R.id.form_tags)
        group.removeAllViews()
        MedicineTag.entries.forEach { tag ->
            val chip = Chip(requireContext()).apply {
                id = View.generateViewId()
                text = tag.title
                isCheckable = true
                isChecked = tag == selectedTag
                chipBackgroundColor = ColorStateList.valueOf(requireContext().getColor(tag.color))
                setTextColor(requireContext().getColor(R.color.white))
                setOnClickListener { selectedTag = tag }
            }
            group.addView(chip)
        }
    }

    private fun configurePersonalControls(view: View) {
        view.findViewById<MaterialButton>(R.id.form_camera).setOnClickListener {
            val target = MedicinePhotoStore.cameraTarget(requireContext())
            cameraFile = target.first
            cameraUri = target.second
            takePhoto.launch(target.second)
        }
        view.findViewById<MaterialButton>(R.id.form_gallery).setOnClickListener { pickPhoto.launch("image/*") }
        view.findViewById<MaterialButton>(R.id.form_remove_photo).setOnClickListener {
            replacePhoto(null)
            renderPhoto(view)
        }
        view.findViewById<RadioGroup>(R.id.form_schedule_mode).setOnCheckedChangeListener { _, checkedId ->
            selectedMode = when (checkedId) {
                R.id.mode_interval -> ScheduleMode.INTERVAL
                R.id.mode_custom -> ScheduleMode.CUSTOM
                else -> ScheduleMode.DAILY
            }
            renderScheduleMode(view)
        }
        view.findViewById<RadioGroup>(R.id.form_schedule_mode).check(when (selectedMode) {
            ScheduleMode.INTERVAL -> R.id.mode_interval
            ScheduleMode.CUSTOM -> R.id.mode_custom
            else -> R.id.mode_daily
        })
        view.findViewById<MaterialButton>(R.id.add_daily_time).setOnClickListener {
            pickTime(12 * 60) { minute ->
                if (minute !in dailyTimes) dailyTimes.add(minute)
                renderDailyTimes(view)
            }
        }
        view.findViewById<MaterialButton>(R.id.form_interval_start).setOnClickListener {
            pickDay(intervalStartDay) { selected ->
                intervalStartDay = selected
                renderScheduleMode(view)
            }
        }
        view.findViewById<MaterialButton>(R.id.form_interval_time).setOnClickListener {
            pickTime(intervalTime) { selected ->
                intervalTime = selected
                renderScheduleMode(view)
            }
        }
        view.findViewById<MaterialButton>(R.id.form_custom_calendar).setOnClickListener {
            MultiDateCalendarDialog.show(requireContext(), customDates) { dates ->
                customDates.clear()
                customDates.putAll(dates)
                renderScheduleMode(view)
            }
        }
        renderDailyTimes(view)
        renderScheduleMode(view)
    }

    private fun renderPersonal(view: View) {
        view.findViewById<LinearLayout>(R.id.personal_fields).isVisible = conditionId != null
        renderPhoto(view)
    }

    private fun renderPhoto(view: View) {
        PhotoPreview.show(view.findViewById<ImageView>(R.id.form_photo_preview), photoPath)
        view.findViewById<MaterialButton>(R.id.form_remove_photo).isVisible = photoPath != null
    }

    private fun renderScheduleMode(view: View) {
        view.findViewById<LinearLayout>(R.id.daily_fields).isVisible = selectedMode == ScheduleMode.DAILY
        view.findViewById<LinearLayout>(R.id.interval_fields).isVisible = selectedMode == ScheduleMode.INTERVAL
        view.findViewById<LinearLayout>(R.id.custom_fields).isVisible = selectedMode == ScheduleMode.CUSTOM
        view.findViewById<MaterialButton>(R.id.form_interval_start).text = "Начало: ${DayNumbers.format(intervalStartDay)}"
        view.findViewById<MaterialButton>(R.id.form_interval_time).text = "Время: ${formatTime(intervalTime)}"
        view.findViewById<TextView>(R.id.form_custom_summary).text = if (customDates.isEmpty()) "Даты не выбраны"
            else customDates.toSortedMap().entries.joinToString("\n") { "${DayNumbers.format(it.key)} · ${formatTime(it.value)}" }
    }

    private fun renderDailyTimes(view: View) {
        val list = view.findViewById<LinearLayout>(R.id.daily_time_list)
        list.removeAllViews()
        dailyTimes.sorted().forEach { minute ->
            val button = MaterialButton(requireContext()).apply {
                text = "${formatTime(minute)}   ×"
                setOnClickListener {
                    dailyTimes.remove(minute)
                    renderDailyTimes(view)
                }
            }
            list.addView(button)
        }
    }

    private fun pickDay(initial: Long, onSelect: (Long) -> Unit) {
        val calendar = DayNumbers.calendar(initial)
        DatePickerDialog(requireContext(), { _, year, month, day ->
            onSelect(DayNumbers.of(year, month, day))
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun pickTime(initial: Int, onSelect: (Int) -> Unit) {
        TimePickerDialog(requireContext(), { _, hour, minute -> onSelect(hour * 60 + minute) },
            initial / 60, initial % 60, true).show()
    }

    private fun importPhoto(source: Uri) {
        try {
            replacePhoto(MedicinePhotoStore.copyToPrivateStorage(requireContext(), source))
            view?.let { renderPhoto(it) }
        } catch (_: Exception) {
            Toast.makeText(requireContext(), "Не удалось добавить фото", Toast.LENGTH_LONG).show()
        }
    }

    private fun replacePhoto(newPath: String?) {
        if (photoPath != originalPhotoPath) photoPath?.let { File(it).delete() }
        photoPath = newPath
    }

    private fun cleanupUnsavedPhoto() {
        if (photoPath != originalPhotoPath) photoPath?.let { File(it).delete() }
    }

    private fun discardAndClose() { cleanupUnsavedPhoto(); close() }
    private fun close() = (requireActivity() as MainActivity).closeForm()

    override fun onDestroy() {
        if (isRemoving && !committed) cleanupUnsavedPhoto()
        super.onDestroy()
    }

    private fun fill(view: View, medicine: MedicineEntity) {
        view.findViewById<TextInputEditText>(R.id.form_name).setText(medicine.name)
        view.findViewById<TextInputEditText>(R.id.form_quantity).setText(medicine.quantity.toString())
        view.findViewById<TextInputEditText>(R.id.form_unit).setText(medicine.unit)
        view.findViewById<TextInputEditText>(R.id.form_note).setText(medicine.note)
        catalogKey = medicine.catalogKey
        selectedTag = MedicineTag.from(medicine.tagColor)
        renderTags(view)
        conditionId = medicine.conditionId
        expiryDay = medicine.expiryDay
        view.findViewById<MaterialButton>(R.id.form_expiry).text = "Годен до ${DayNumbers.format(medicine.expiryDay)}"
        originalPhotoPath = medicine.photoPath
        photoPath = medicine.photoPath
        selectedMode = runCatching { ScheduleMode.valueOf(medicine.scheduleMode) }.getOrDefault(ScheduleMode.DAILY)
        dailyTimes.clear()
        dailyTimes.addAll(parseTimes(medicine.scheduleTimes).ifEmpty { listOf(12 * 60) })
        intervalDays = medicine.intervalDays
        view.findViewById<TextInputEditText>(R.id.form_interval_days).setText(intervalDays.toString())
        intervalStartDay = medicine.scheduleStartDay ?: DayNumbers.today()
        intervalTime = parseTimes(medicine.scheduleTimes).firstOrNull() ?: 12 * 60
        customDates.clear()
        viewModel.plannedDoses.value.orEmpty().filter { it.medicineId == medicine.id }
            .forEach { customDates[it.day] = it.minuteOfDay }
        renderPersonal(view)
        configurePersonalControls(view)
    }

    private fun restore(state: Bundle) {
        expiryDay = if (state.containsKey(STATE_EXPIRY)) state.getLong(STATE_EXPIRY) else null
        catalogKey = state.getString(STATE_CATALOG)
        conditionId = state.getLong(STATE_CONDITION).takeIf { it > 0 }
        photoPath = state.getString(STATE_PHOTO)
        originalPhotoPath = state.getString(STATE_ORIGINAL_PHOTO)
        selectedMode = runCatching { ScheduleMode.valueOf(state.getString(STATE_MODE).orEmpty()) }.getOrDefault(ScheduleMode.DAILY)
        selectedTag = MedicineTag.from(state.getString(STATE_TAG).orEmpty())
        dailyTimes.clear()
        dailyTimes.addAll(state.getIntArray(STATE_DAILY)?.toList().orEmpty())
        intervalStartDay = state.getLong(STATE_START, DayNumbers.today())
        intervalTime = state.getInt(STATE_INTERVAL_TIME, 12 * 60)
        customDates.clear()
        val days = state.getLongArray(STATE_CUSTOM_DAYS) ?: longArrayOf()
        val times = state.getIntArray(STATE_CUSTOM_TIMES) ?: intArrayOf()
        days.indices.forEach { index -> if (index < times.size) customDates[days[index]] = times[index] }
        state.getString(STATE_CAMERA_FILE)?.let { cameraFile = File(it) }
        state.getString(STATE_CAMERA_URI)?.let { cameraUri = Uri.parse(it) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        expiryDay?.let { outState.putLong(STATE_EXPIRY, it) }
        outState.putString(STATE_CATALOG, catalogKey)
        outState.putLong(STATE_CONDITION, conditionId ?: 0L)
        outState.putString(STATE_PHOTO, photoPath)
        outState.putString(STATE_ORIGINAL_PHOTO, originalPhotoPath)
        outState.putString(STATE_MODE, selectedMode.name)
        outState.putString(STATE_TAG, selectedTag.name)
        outState.putIntArray(STATE_DAILY, dailyTimes.toIntArray())
        outState.putLong(STATE_START, intervalStartDay)
        outState.putInt(STATE_INTERVAL_TIME, intervalTime)
        outState.putLongArray(STATE_CUSTOM_DAYS, customDates.keys.toLongArray())
        outState.putIntArray(STATE_CUSTOM_TIMES, customDates.values.toIntArray())
        outState.putString(STATE_CAMERA_FILE, cameraFile?.absolutePath)
        outState.putString(STATE_CAMERA_URI, cameraUri?.toString())
        super.onSaveInstanceState(outState)
    }

    companion object {
        private const val ARG_ID = "medicine_id"
        private const val ARG_NAME = "medicine_name"
        private const val ARG_CATALOG_KEY = "catalog_key"
        private const val ARG_CONDITION_ID = "condition_id"
        private const val STATE_EXPIRY = "expiry_day"
        private const val STATE_CATALOG = "catalog"
        private const val STATE_CONDITION = "condition"
        private const val STATE_PHOTO = "photo"
        private const val STATE_ORIGINAL_PHOTO = "original_photo"
        private const val STATE_MODE = "mode"
        private const val STATE_TAG = "tag"
        private const val STATE_DAILY = "daily_times"
        private const val STATE_START = "start_day"
        private const val STATE_INTERVAL_TIME = "interval_time"
        private const val STATE_CUSTOM_DAYS = "custom_days"
        private const val STATE_CUSTOM_TIMES = "custom_times"
        private const val STATE_CAMERA_FILE = "camera_file"
        private const val STATE_CAMERA_URI = "camera_uri"

        fun newInstance(id: Long, name: String?, catalogKey: String?, conditionId: Long?): MedicineFormFragment =
            MedicineFormFragment().apply {
                arguments = Bundle().apply {
                    putLong(ARG_ID, id)
                    putString(ARG_NAME, name)
                    putString(ARG_CATALOG_KEY, catalogKey)
                    putLong(ARG_CONDITION_ID, conditionId ?: 0L)
                }
            }
    }
}
