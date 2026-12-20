package io.github.zzpby.tickcount.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zzpby.tickcount.R
import io.github.zzpby.tickcount.domain.CountdownListEntry
import io.github.zzpby.tickcount.domain.daysFromToday
import io.github.zzpby.tickcount.ui.theme.CardGap
import io.github.zzpby.tickcount.ui.theme.CardShape
import io.github.zzpby.tickcount.ui.theme.EVENT_WASH_ALPHA
import io.github.zzpby.tickcount.ui.theme.PillShape
import io.github.zzpby.tickcount.ui.theme.eventAccent
import io.github.zzpby.tickcount.ui.theme.hairline
import java.time.LocalDate
import kotlin.math.abs

/**
 * One countdown as a card.
 *
 * The day count is the largest thing on it, in a column of its own on the left, because the
 * number is what the card exists to say: the name only says which countdown it is. Everything
 * else — the date, the time, the tags — is quiet underneath, on one line each, so a list of
 * these can be read by scanning the left column alone.
 *
 * Shared between the home screen and the calendar's day list, which are the same list of the
 * same things seen through two different filters.
 */
@Composable
fun EventCard(
    entry: CountdownListEntry,
    today: LocalDate,
    /**
     * The quiet line under the name. The date on the home list, the time on a calendar day,
     * where every card already shares one date.
     */
    detailText: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val event = entry.event
    val scheme = MaterialTheme.colorScheme
    // Null hue means the countdown has no colour of its own, and the fallback is the theme's
    // accent — which is what keeps the default card looking deliberate rather than like a
    // swatch that failed to load.
    val accent = eventAccent(event.colorHue)
    val days = daysFromToday(event.date, today)
    val urgency = when {
        days <= 0 -> Color(0xFFE53935)
        days <= 3 -> Color(0xFFB8860B)
        days <= 7 -> Color(0xFFFB8C00)
        else -> null
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = CardGap / 2)
            .clip(CardShape)
            .background(scheme.surfaceContainerHigh)
            // Only a countdown that was given a colour tints its card. Washing the default
            // would wash it in the theme's own accent, making every card look chosen when
            // none of them are.
            .then(
                if (event.colorHue != null) {
                    Modifier.background(accent.copy(alpha = EVENT_WASH_ALPHA))
                } else {
                    Modifier
                }
            )
            .hairline(CardShape)
            // A long press is the way to the three things a countdown's own screen does
            // without the trip into it; a tap still opens that screen.
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DayCount(
            days = daysFromToday(event.date, today),
            isPast = entry.isPast,
            accent = urgency ?: accent,
        )

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // A pinned countdown says so on the card; otherwise the only sign of it is
                // that it keeps turning up first, which looks like a bug.
                if (event.pinned) {
                    PinnedBadge()
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = urgency ?: scheme.onSurface,
                )
            }

            Spacer(Modifier.height(1.dp))
            // Date and the action share one line at one size: what has to be done
            // before the date is the useful half, tags stay in the editor.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = scheme.onSurfaceVariant,
                )
                if (event.action.isNotBlank()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = event.action.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = urgency ?: accent,
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

/**
 * How far off the countdown is, in the three-line form the left column uses: a caption, the
 * number, and what it counts.
 *
 * Today, tomorrow and yesterday stay words. A "0 days" would be arithmetic where a word is
 * shorter and says more, and it would be the one card in the list that reads as a bug.
 */
@Composable
private fun DayCount(days: Long, isPast: Boolean, accent: Color) {
    val scheme = MaterialTheme.colorScheme

    when (days) {
        0L -> CountWord(stringResource(R.string.widget_today), accent)
        1L -> CountWord(stringResource(R.string.widget_tomorrow), accent)
        -1L -> CountWord(stringResource(R.string.list_yesterday), scheme.error)
        else -> {
            // One horizontal line — caption, number, unit — instead of the old
            // three-line stack, so a card is only as tall as its text column.
            Row(verticalAlignment = Alignment.CenterVertically) {
                val caption = stringResource(
                    if (isPast) R.string.card_caption_past else R.string.card_caption_future
                )
                if (caption.isNotBlank()) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Text(
                    text = abs(days).toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isPast) scheme.error else accent,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        if (isPast) R.string.card_unit_past else R.string.card_unit_future
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One of the three short words that stands in for a number: today, tomorrow, yesterday. */
@Composable
private fun CountWord(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineSmall,
        color = color,
    )
}

@Composable
private fun PinnedBadge() {
    Text(
        text = stringResource(R.string.label_pinned),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier
            .clip(PillShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 7.dp, vertical = 1.dp),
    )
}
