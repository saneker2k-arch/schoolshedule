package com.example.schedule

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class Lesson(val name: String, val start: LocalTime, val end: LocalTime)

data class ScheduleView(
    val title: String,
    val subtitle: String,
    val lessons: List<Lesson>,
    val current: Int,       // индекс идущего урока или -1
    val doneBefore: Int,    // уроки с индексом меньше этого уже прошли
    val progress: Float,    // 0..1 или -1, если полоску не показываем
    val topRight: String    // надпись справа сверху, например "2 урок"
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

    private fun minsLeft(now: LocalTime, end: LocalTime): Long {
        val sec = Duration.between(now, end).seconds
        return (sec + 59) / 60
    }

    private fun frac(from: LocalTime, to: LocalTime, now: LocalTime): Float {
        val total = Duration.between(from, to).seconds.toFloat()
        val el = Duration.between(from, now).seconds.toFloat()
        return if (total <= 0f) 0f else (el / total).coerceIn(0f, 1f)
    }

    fun view(now: LocalDateTime): ScheduleView {
        val today = now.toLocalDate()
        val l = lessonsFor(today.dayOfWeek)
        val t = now.toLocalTime()

        if (l.isNotEmpty()) {
            val cur = l.indexOfFirst { !t.isBefore(it.start) && t.isBefore(it.end) }
            if (cur >= 0) {
                return ScheduleView(
                    l[cur].name, "до конца ${minsLeft(t, l[cur].end)} мин", l, cur, cur,
                    frac(l[cur].start, l[cur].end, t), "${cur + 1} урок"
                )
            }
            val next = l.indexOfFirst { t.isBefore(it.start) }
            if (next > 0) {
                return ScheduleView(
                    "Перемена",
                    "до звонка ${minsLeft(t, l[next].start)} мин · дальше ${l[next].name}",
                    l, -1, next, frac(l[next - 1].end, l[next].start, t), "перемена"
                )
            }
            if (next == 0) {
                return ScheduleView("Скоро уроки", "первый в ${time(l[0].start)} · ${l[0].name}", l, -1, 0, -1f, "")
            }
        }

        // Уроки закончились или выходной: показываем ближайший учебный день
        var d = today.plusDays(1)
        while (lessonsFor(d.dayOfWeek).isEmpty()) d = d.plusDays(1)
        val nl = lessonsFor(d.dayOfWeek)
        val whenText = if (d == today.plusDays(1)) "завтра" else whenWord.getValue(d.dayOfWeek)
        val title = if (l.isEmpty()) "Выходной" else "Уроки закончились"
        return ScheduleView(title, "$whenText: ${nl.size} уроков, начало в ${time(nl[0].start)}", nl, -1, 0, -1f, "")
    }

    // Две короткие строки для маленького виджета: "сейчас" и "дальше"
    fun brief(now: LocalDateTime): Pair<String, String> {
        val l = lessonsFor(now.dayOfWeek)
        val t = now.toLocalTime()
        if (l.isNotEmpty()) {
            val cur = l.indexOfFirst { !t.isBefore(it.start) && t.isBefore(it.end) }
            if (cur >= 0) {
                val second = if (cur + 1 < l.size) "Дальше: ${l[cur + 1].name} в ${time(l[cur + 1].start)}" else "Это последний урок"
                return "Сейчас: ${l[cur].name} · ещё ${minsLeft(t, l[cur].end)} мин" to second
            }
            val next = l.indexOfFirst { t.isBefore(it.start) }
            if (next > 0) return "Перемена · ещё ${minsLeft(t, l[next].start)} мин" to "Дальше: ${l[next].name}"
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

    // Ближайший звонок или полночь
    fun nextBoundary(now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate()
        val c = mutableListOf(today.plusDays(1).atStartOfDay())
        lessonsFor(today.dayOfWeek).forEach {
            c += today.atTime(it.start)
            c += today.atTime(it.end)
        }
        return c.filter { it.isAfter(now) }.sorted().first()
    }

    // Когда обновить виджет: каждую минуту, пока идут уроки, иначе на ближайшем звонке
    fun nextUpdate(now: LocalDateTime): LocalDateTime {
        val b = nextBoundary(now)
        val l = lessonsFor(now.dayOfWeek)
        val t = now.toLocalTime()
        val active = l.isNotEmpty() && !t.isBefore(l.first().start) && t.isBefore(l.last().end)
        if (active) {
            val m = now.plusMinutes(1).withSecond(0).withNano(0)
            return if (m.isBefore(b)) m else b
        }
        return b
    }
}
