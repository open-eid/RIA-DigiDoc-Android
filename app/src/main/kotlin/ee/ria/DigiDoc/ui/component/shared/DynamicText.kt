// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc.ui.component.shared

import android.util.Patterns
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration.Companion.Underline
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import ee.ria.DigiDoc.R
import ee.ria.DigiDoc.ui.theme.Dimensions.LINE_HEIGHT

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun DynamicText(
    modifier: Modifier,
    text: String,
    textStyle: TextStyle =
        TextStyle(
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = MaterialTheme.typography.bodyLarge.fontSize,
            textAlign = TextAlign.Start,
            lineHeight = TextUnit(LINE_HEIGHT, TextUnitType.Sp),
        ),
) {
    val linkStyles = linkStyles(MaterialTheme.colorScheme.primary)
    val linkText = stringResource(R.string.link)
    val annotatedText = createAnnotatedStringWithLinks(text, linkStyles)
    val hasLinks = annotatedText.getLinkAnnotations(0, annotatedText.length).isNotEmpty()

    BasicText(
        modifier =
            modifier
                .fillMaxWidth()
                .semantics {
                    if (hasLinks) {
                        contentDescription = "$text, $linkText"
                    }
                    testTagsAsResourceId = true
                }.testTag("dynamicTextMessage"),
        text = annotatedText,
        style = textStyle,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun linkStyles(linkColor: Color): TextLinkStyles {
    val focusBackground =
        LocalRippleConfiguration.current?.let { it.color.copy(alpha = it.rippleAlpha?.focusedAlpha ?: 1f) }
            ?: Color.Unspecified
    return TextLinkStyles(
        style =
            SpanStyle(
                color = linkColor,
                textDecoration = Underline,
            ),
        focusedStyle = SpanStyle(background = focusBackground),
    )
}

fun createAnnotatedStringWithLinks(
    text: String,
    linkStyles: TextLinkStyles,
): AnnotatedString {
    val words = text.split(" ")

    return buildAnnotatedString {
        words.forEach { word ->
            if (Patterns.WEB_URL.matcher(word).matches()) {
                withLink(LinkAnnotation.Url(url = word, styles = linkStyles)) {
                    append(word)
                }
            } else {
                append(word)
            }
            append(" ")
        }
    }
}
