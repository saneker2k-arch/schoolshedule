package com.example.schedule

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Lesson(val name: String, val start: LocalTime, val end: LocalTime)

data class ScheduleView(
    val title: String,
    val subtitle: String,
    val lessons: List<Lesson>,
    val current: Int,      // индекс идущего урока или -1
    val doneBefore: Int    // уроки с индексом меньше этого уже прошли
)

object Schedule {

    // Звонки: начало и конец каждого урока
    private val bells = listOf(
        LocalTime.of(9, 0) to LocalTime.of(9, 45),
        LocalTime.of(9, 55) to LocalTime.of(10, 40),
        LocalTime.of(11, 0) to LocalTime.of(11, 45),
        LocalTime.of(12, 5) to LocalTime.of(12, 50),
        LocalTime.of(13, 0) to LocalTime.of(13, 45),
        LocalTime.of(13, 55) to LocalTime.of(14, 40),
        LocalTime.of(14, 55) to LocalTime.of(15, 40),
    )

    // Предметы по дням. Чтобы поменять расписание, правь только этот список
    private val subjects = mapOf(
        DayOfWeek.MONDAY to listOf("Алгебра", "Русский", "Разговоры о важном", "Информатика", "Физика", "Физкультура", "Литература"),
        DayOfWeek.TUESDAY to listOf("История", "Обществознание", "Английский", "Литература", "Геометрия", "Китайский", "Физра"),
        DayOfWeek.WEDNESDAY to listOf("Алгебра", "Английский", "Китайский", "Русский", "ВиС", "Литература"),
        DayOfWeek.THURSDAY to listOf("Геометрия", "Физра", "История", "История", "Английский", "Литература"),
        DayOfWeek.FRIDAY to listOf("Литература", "Физика", "Алгебра", "Китайский", "Проектная деятельность", "Электив"),
        DayOfWeek.SATURDAY to listOf("История", "География", "Обществознание", "Химия", "ОБЖ", "Биология"),
    )

    private val whenWord = mapOf(
        DayOfWeek.MONDAY to "в понедельник",
        DayOfWeek.TUESDAY to "во вторник",
        DayOfWeek.WEDNESDAY to "в среду",
        DayOfWeek.THURSDAY to "в четверг",
        DayOfWeek.FRIDAY to "в пятницу",
        DayOfWeek.SATURDAY to "в субботу",
        DayOfWeek.SUNDAY to "в воскресенье",
    )

    private val fmt = DateTimeFormatter.ofPattern("H:mm")
    fun time(t: LocalTime): String = t.format(fmt)

    fun lessonsFor(day: DayOfWeek): List<Lesson> =
        subjects[day].orEmpty().mapIndexed { i, n -> Lesson(n, bells[i].first, bells[i].second) }

    fun view(now: LocalDateTime): ScheduleView {
        val today = now.toLocalDate()
        val l = lessonsFor(today.dayOfWeek)
        val t = now.toLocalTime()

        if (l.isNotEmpty()) {
            val cur = l.indexOfFirst { !t.isBefore(it.start) && t.isBefore(it.end) }
            if (cur >= 0) {
                return ScheduleView(l[cur].name, "до ${time(l[cur].end)}", l, cur, cur)
            }
            val next = l.indexOfFirst { t.isBefore(it.start) }
            if (next > 0) {
                return ScheduleView(
                    "Перемена",
                    "до ${time(l[next].start)} · дальше ${l[next].name}",
                    l, -1, next
                )
            }
            if (next == 0) {
                return ScheduleView("Скоро уроки", "первый в ${time(l[0].start)} · ${l[0].name}", l, -1, 0)
            }
        }

        // Уроки закончились или выходной: показываем ближайший учебный день
        var d = today.plusDays(1)
        while (lessonsFor(d.dayOfWeek).isEmpty()) d = d.plusDays(1)
        val nl = lessonsFor(d.dayOfWeek)
        val whenText = if (d == today.plusDays(1)) "завтра" else whenWord.getValue(d.dayOfWeek)
        val title = if (l.isEmpty()) "Выходной" else "Уроки закончились"
        return ScheduleView(title, "$whenText: ${nl.size} уроков, начало в ${time(nl[0].start)}", nl, -1, 0)
    }

    // Две короткие строки для маленького виджета и уведомления: "сейчас" и "дальше"
    fun brief(now: LocalDateTime): Pair<String, String> {
        val l = lessonsFor(now.dayOfWeek)
        val t = now.toLocalTime()
        if (l.isNotEmpty()) {
            val cur = l.indexOfFirst { !t.isBefore(it.start) && t.isBefore(it.end) }
            if (cur >= 0) {
                val second = if (cur + 1 < l.size) "Дальше: ${l[cur + 1].name} в ${time(l[cur + 1].start)}" else "Это последний урок"
                return "Сейчас: ${l[cur].name} · до ${time(l[cur].end)}" to second
            }
            val next = l.indexOfFirst { t.isBefore(it.start) }
            if (next > 0) return "Перемена до ${time(l[next].start)}" to "Дальше: ${l[next].name}"
            if (next == 0) return "Уроки в ${time(l[0].start)}" to "Первый: ${l[0].name}"
        }
        val today = now.toLocalDate()
        var d = today.plusDays(1)
        while (lessonsFor(d.dayOfWeek).isEmpty()) d = d.plusDays(1)
        val nl = lessonsFor(d.dayOfWeek)
        val title = if (l.isEmpty()) "Выходной" else "Уроки закончились"
        val whenText = if (d == today.plusDays(1)) "Завтра" else whenWord.getValue(d.dayOfWeek).replaceFirstChar { it.uppercase() }
        return title to "$whenText: ${nl[0].name} в ${time(nl[0].start)}"
    }

    // Ближайший момент, когда надо обновить виджет
    fun nextBoundary(now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate()
        val c = mutableListOf(today.plusDays(1).atStartOfDay())
        lessonsFor(today.dayOfWeek).forEach {
            c += today.atTime(it.start)
            c += today.atTime(it.end)
        }
        return c.filter { it.isAfter(now) }.sorted().first()
    }
}
