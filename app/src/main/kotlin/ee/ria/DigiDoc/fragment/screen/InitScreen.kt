// SPDX-FileCopyrightText: Estonian Information System Authority
// SPDX-License-Identifier: LGPL-2.1-or-later

@file:Suppress("PackageName", "FunctionName")

package ee.ria.DigiDoc.fragment.screen

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import ee.ria.DigiDoc.R
import ee.ria.DigiDoc.ui.component.menu.LanguageChoiceButtonGroup
import ee.ria.DigiDoc.ui.theme.Dimensions.LPadding
import ee.ria.DigiDoc.ui.theme.Dimensions.MPadding
import ee.ria.DigiDoc.ui.theme.Dimensions.XLPadding
import ee.ria.DigiDoc.ui.theme.Dimensions.iconSizeXXL
import ee.ria.DigiDoc.ui.theme.Dimensions.zeroPadding
import ee.ria.DigiDoc.ui.theme.RIADigiDocTheme
import ee.ria.DigiDoc.utils.Route

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun InitScreen(
    modifier: Modifier = Modifier,
    navController: NavHostController,
) {
    val appName = stringResource(id = R.string.app_name)
    val logoDescription = stringResource(id = R.string.app_logo_description, appName)
    val riaName = stringResource(id = R.string.ria)
    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier =
            modifier
                .semantics {
                    testTagsAsResourceId = true
                }.testTag("initScreen")
                .systemBarsPadding()
                .fillMaxSize(),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = maxHeight)
                    .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier.clearAndSetSemantics { contentDescription = logoDescription },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        painterResource(id = R.drawable.image_eesti_shield),
                        contentDescription = null,
                        modifier =
                            Modifier
                                .height(iconSizeXXL)
                                .padding(
                                    start = XLPadding,
                                    top = LPadding,
                                    bottom = zeroPadding,
                                    end = XLPadding,
                                ),
                    )
                    Text(
                        text = stringResource(id = R.string.digidoc_all_caps),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                        modifier =
                            Modifier
                                .padding(bottom = LPadding)
                                .fillMaxWidth()
                                .wrapContentHeight(),
                    )
                }
                LanguageChoiceButtonGroup(
                    onClickAction = {
                        navController.navigate(
                            Route.Home.route,
                        )
                    },
                )
            }

            val baseStyle = MaterialTheme.typography.displaySmall
            Text(
                text =
                    smallCapsText(
                        text = riaName,
                        normalSize = baseStyle.fontSize,
                        smallCapsSize = baseStyle.fontSize * 0.8f,
                    ),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                modifier =
                    Modifier
                        .padding(bottom = MPadding)
                        .fillMaxWidth()
                        .wrapContentHeight()
                        .semantics {
                            contentDescription = riaName
                        },
            )
        }
    }
}

fun smallCapsText(
    text: String,
    normalSize: TextUnit,
    smallCapsSize: TextUnit,
): AnnotatedString =
    buildAnnotatedString {
        text.forEach { ch ->
            if (ch.isLowerCase()) {
                withStyle(
                    SpanStyle(fontSize = smallCapsSize),
                ) {
                    append(ch.uppercaseChar())
                }
            } else {
                withStyle(
                    SpanStyle(fontSize = normalSize),
                ) {
                    append(ch)
                }
            }
        }
    }

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun InitScreenPreview() {
    val navController = rememberNavController()
    RIADigiDocTheme {
        InitScreen(
            navController = navController,
        )
    }
}
