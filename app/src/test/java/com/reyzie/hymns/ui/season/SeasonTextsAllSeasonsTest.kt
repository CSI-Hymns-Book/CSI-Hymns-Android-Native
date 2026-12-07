package com.reyzie.hymns.ui.season

import com.reyzie.hymns.ui.season.scene.SeasonSceneKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/** Every season's words, pictures and panel look (Easter 2027 = 28 March). */
class SeasonTextsAllSeasonsTest {

    private fun on(m: Int, d: Int) = requireNotNull(LiturgicalCalendar.seasonOn(LocalDate.of(2027, m, d)))

    private fun assertPresentation(
        expected: SeasonPresentation,
        actual: SeasonPresentation,
    ) = assertEquals(expected, actual)

    @Test
    fun `ash wednesday`() = assertPresentation(
        SeasonPresentation(
            SeasonSceneKind.ROAD, SeasonEmblem.LAMP, "Day 1 of 40", "Lent · day 1 of 40", "The wilderness",
            "Forty days and forty nights · Matthew 4:2", "Lenten service", SeasonPanelLook.DUSK, "Day 1", 196f,
        ),
        SeasonTexts.present(on(2, 10)),
    )

    @Test
    fun `laetare sunday`() = assertPresentation(
        SeasonPresentation(
            SeasonSceneKind.ROAD, SeasonEmblem.LAMP, "Laetare Sunday", "Lent · Laetare Sunday", "Rejoice",
            "Rejoice ye with Jerusalem · Isaiah 66:10", "Lenten service", SeasonPanelLook.DUSK, "Day 22", 196f,
        ),
        SeasonTexts.present(on(3, 7)),
    )

    @Test
    fun `palm sunday`() = assertPresentation(
        SeasonPresentation(
            SeasonSceneKind.ROAD, SeasonEmblem.PALM, "Palm Sunday", "Holy Week · Palm Sunday", "Hosanna",
            "Blessed is he that cometh · Matthew 21:9", "Holy Week", SeasonPanelLook.DUSK, "Palm Sunday", 196f,
        ),
        SeasonTexts.present(on(3, 21)),
    )

    @Test
    fun `plain holy week day`() = assertPresentation(
        SeasonPresentation(
            SeasonSceneKind.ROAD, SeasonEmblem.LAMP, "Holy Week", "Holy Week · day 35 of 40", "Toward Jerusalem",
            "He stedfastly set his face to go · Luke 9:51", "Holy Week", SeasonPanelLook.DUSK, "Holy Week", 196f,
        ),
        SeasonTexts.present(on(3, 22)),
    )

    @Test
    fun `maundy thursday`() = assertPresentation(
        SeasonPresentation(
            SeasonSceneKind.ROAD, SeasonEmblem.LAMP, "Maundy Thursday", "Holy Week · Maundy Thursday", "In remembrance",
            "This do in remembrance of me · Luke 22:19", "Holy Week", SeasonPanelLook.DUSK, "Maundy Thursday", 196f,
        ),
        SeasonTexts.present(on(3, 25)),
    )

    @Test
    fun `good friday`() = assertPresentation(
        SeasonPresentation(
            SeasonSceneKind.FRIDAY, SeasonEmblem.CROSS, "Good Friday", "Holy Week · Good Friday", "It is finished",
            "John 19:30 · the sixth to the ninth hour", "Three hours", SeasonPanelLook.DARK, "Good Friday", 128f,
        ),
        SeasonTexts.present(on(3, 26)),
    )

    private val holySaturday = SeasonPresentation(
        SeasonSceneKind.TOMB, SeasonEmblem.LILY, "Holy Saturday", "Holy Week · Holy Saturday", "The stone is sealed",
        "Matthew 27:66 · Easter dawns tomorrow", "Easter vigil", SeasonPanelLook.DARK, "Holy Saturday", 200f,
    )

    @Test
    fun `holy saturday has no intro`() {
        assertPresentation(holySaturday, SeasonTexts.present(on(3, 27)))
        assertPresentation(holySaturday, SeasonTexts.present(on(3, 27), introDone = false))
    }

    @Test
    fun `easter day before and after the intro`() {
        val day = on(3, 28)
        assertPresentation(holySaturday.copy(introKey = "easter_2027-03-28"), SeasonTexts.present(day, introDone = false))
        assertPresentation(
            SeasonPresentation(
                SeasonSceneKind.TOMB, SeasonEmblem.LILY, "He is risen", "Easter Sunday", "He is risen",
                "Matthew 28:6 · Christ is risen indeed", "Easter service", SeasonPanelLook.LIGHT, "He is risen", 200f,
                introKey = "easter_2027-03-28",
            ),
            SeasonTexts.present(day),
        )
    }

    @Test
    fun `easter week days two to eight`() {
        assertPresentation(
            SeasonPresentation(
                SeasonSceneKind.GARDEN, SeasonEmblem.LILY, "Day 2 of 40", "Easter week · day 2 of 40", "He is risen",
                "Matthew 28:6 · Ascension in 38 days", "Easter service", SeasonPanelLook.LIGHT, "He is risen", 200f,
            ),
            SeasonTexts.present(on(3, 29)),
        )
        assertEquals("Easter week · day 8 of 40", SeasonTexts.present(on(4, 4)).small)
        assertNull(SeasonTexts.present(on(4, 4)).introKey)
    }

    @Test
    fun `eastertide emmaus and galilee`() {
        assertPresentation(
            SeasonPresentation(
                SeasonSceneKind.EMMAUS, SeasonEmblem.FISH, "Day 9 of 40", "Eastertide · day 9 of 40", "The road to Emmaus",
                "Luke 24:32 · Ascension in 31 days", "Sunday", SeasonPanelLook.DUSK, "Day 9", 236f,
            ),
            SeasonTexts.present(on(4, 5)),
        )
        assertPresentation(
            SeasonPresentation(
                SeasonSceneKind.GALILEE, SeasonEmblem.FISH, "Day 22 of 40", "Eastertide · day 22 of 40", "Breakfast by the sea",
                "John 21:12 · Ascension in 18 days", "Sunday", SeasonPanelLook.SEA, "Day 22", 236f,
            ),
            SeasonTexts.present(on(4, 18)),
        )
    }

    @Test
    fun `singular and plural day counts`() {
        assertEquals("John 21:12 · Ascension in 1 day", SeasonTexts.present(on(5, 5)).sub)
        assertEquals("John 21:12 · Ascension in 2 days", SeasonTexts.present(on(5, 4)).sub)
        assertEquals("Acts 1:11 · Pentecost in 1 day", SeasonTexts.present(on(5, 15)).sub)
        assertEquals("Acts 1:11 · Pentecost in 2 days", SeasonTexts.present(on(5, 14)).sub)
        assertEquals("Matthew 28:6 · Ascension in 32 days", SeasonTexts.present(on(4, 4)).sub)
    }

    @Test
    fun `ascension day intro and the days after`() {
        val day = on(5, 6)
        val before = SeasonTexts.present(day, introDone = false)
        assertPresentation(
            SeasonPresentation(
                SeasonSceneKind.ASCENSION, SeasonEmblem.CLOUD, "Ascension", "Ascension Day · the fortieth day",
                "He was taken up", "Acts 1:9 · Pentecost in 10 days", "Ascension", SeasonPanelLook.SKY, "Ascension", 120f,
                introKey = "ascension_2027-05-06",
            ),
            before,
        )
        assertPresentation(before.copy(title = "He ascended", sub = "Acts 1:11 · Pentecost in 10 days"), SeasonTexts.present(day))
        val later = SeasonTexts.present(on(5, 7), introDone = false)
        assertEquals("Ascensiontide", later.small)
        assertEquals("He ascended", later.title)
        assertNull(later.introKey)
    }

    @Test
    fun `intro keys only on easter day and ascension day`() {
        var date = LocalDate.of(2027, 2, 10)
        val keyed = mutableListOf<String>()
        while (date.isBefore(LocalDate.of(2027, 5, 16))) {
            SeasonTexts.present(requireNotNull(LiturgicalCalendar.seasonOn(date))).introKey?.let { keyed += it }
            date = date.plusDays(1)
        }
        assertEquals(listOf("easter_2027-03-28", "ascension_2027-05-06"), keyed)
    }

    @Test
    fun `list titles and season names`() {
        val titles = LiturgicalSeason.entries.associateWith { SeasonTexts.listTitle(it) }
        assertEquals(
            mapOf(
                LiturgicalSeason.LENT to "Lenten hymns", LiturgicalSeason.HOLY_WEEK to "Passion hymns",
                LiturgicalSeason.GOOD_FRIDAY to "Passion hymns", LiturgicalSeason.HOLY_SATURDAY to "Easter hymns",
                LiturgicalSeason.EASTER_WEEK to "Easter hymns", LiturgicalSeason.EASTERTIDE to "Eastertide hymns",
                LiturgicalSeason.ASCENSION to "Ascension hymns",
            ),
            titles,
        )
        val today = LocalDate.of(2026, 12, 7)
        val names = LiturgicalSeason.entries.map { SeasonTexts.seasonName(LiturgicalCalendar.representative(it, today)) }
        assertEquals(listOf("Lent", "Holy Week", "Good Friday", "Holy Saturday", "Easter", "Eastertide", "Ascension"), names)
    }
}
