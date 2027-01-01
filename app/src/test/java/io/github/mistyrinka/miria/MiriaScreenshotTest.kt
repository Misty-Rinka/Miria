package io.github.mistyrinka.miria

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.android.resources.Density
import io.github.mistyrinka.miria.data.MiriaFontWeightSetting
import io.github.mistyrinka.miria.model.BrowserMode
import io.github.mistyrinka.miria.model.MiriaUiState
import io.github.mistyrinka.miria.model.browserCollapsedMessages
import io.github.mistyrinka.miria.model.browserExpandedMessages
import io.github.mistyrinka.miria.model.browserWorkingMessages
import io.github.mistyrinka.miria.model.defaultCallMessages
import io.github.mistyrinka.miria.model.defaultIdleMessages
import io.github.mistyrinka.miria.ui.screens.AttachmentSheet
import io.github.mistyrinka.miria.ui.screens.CallScreen
import io.github.mistyrinka.miria.ui.screens.CharacterPickerScreen
import io.github.mistyrinka.miria.ui.screens.ChatScreen
import io.github.mistyrinka.miria.ui.screens.DrawerHost
import io.github.mistyrinka.miria.ui.screens.FocusedCharacterScreen
import io.github.mistyrinka.miria.ui.screens.FontSettingsScreen
import io.github.mistyrinka.miria.ui.screens.QuestionOfDaySheet
import io.github.mistyrinka.miria.ui.screens.SummarySettingsScreen
import io.github.mistyrinka.miria.ui.theme.MiriaPalettes
import io.github.mistyrinka.miria.ui.theme.MiriaTheme
import org.junit.Rule
import org.junit.Test

class MiriaScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig(
            screenWidth = 1080,
            screenHeight = 2340,
            density = Density(420)
        ),
        theme = "android:Theme.Material.Light.NoActionBar"
    )

    @Test
    fun screen01_chat_idle() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                    onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                    onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                    onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                )
            }
        }
    }

    @Test
    fun screen02_browser_collapsed() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        browserMode = BrowserMode.Collapsed,
                        isBrowserWorking = true,
                        contextChipLabel = "Jeju Stay",
                        messages = browserCollapsedMessages()
                    ),
                    onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                    onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                    onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                )
            }
        }
    }

    @Test
    fun screen03_browser_expanded() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        browserMode = BrowserMode.Expanded,
                        contextChipLabel = "Jeju Stay",
                        messages = browserExpandedMessages()
                    ),
                    onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                    onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                    onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                )
            }
        }
    }

    @Test
    fun screen04_focused_character() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.NoonNap) {
                FocusedCharacterScreen(
                    previousLine = "Ten minutes before, please.",
                    currentReply = "I’ll remind you at 5:32.",
                    inputText = "", onInputChange = {}, onDismiss = {},
                    onPlusClick = {}, onMicOrSendClick = {}
                )
            }
        }
    }

    @Test
    fun screen05_call() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.CallPink) {
                CallScreen(
                    timerText = "0:05", calleeName = "Olive & Fig", calleeNumber = "02-0000-1234",
                    statusText = "Miria is speaking", messages = defaultCallMessages(),
                    inputText = "", onInputChange = {}, onHangUp = {}, onSend = {}
                )
            }
        }
    }

    @Test
    fun screen06_drawer() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                DrawerHost(
                    isOpen = true, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    onSummaryClick = {}, onCreditsClick = {}, onDisplayClick = {}, onPrivacyClick = {},
                    onLanguageClick = {}, onSignOutClick = {}, dragProgressOverride = 1f
                ) {
                    ChatScreen(
                        state = MiriaUiState(browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                        onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                        onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                    )
                }
            }
        }
    }

    @Test
    fun screen07_question_of_day() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.NoonNap) {
                QuestionOfDaySheet(onDismiss = {}, onSelectOption = {})
            }
        }
    }

    @Test
    fun screen08_character_picker() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                CharacterPickerScreen(selected = MiriaPalettes.DawnMist, onSelect = {}, onDone = {})
            }
        }
    }

    @Test
    fun screen09_summary_settings() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.SummaryLavender) {
                SummarySettingsScreen(
                    settings = io.github.mistyrinka.miria.model.SummarySettings(),
                    onUpdate = {}, onDone = {}
                )
            }
        }
    }

    @Test
    fun screen10_attachment_sheet() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                Box(modifier = Modifier.fillMaxSize()) {
                    ChatScreen(
                        state = MiriaUiState(browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                        onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                        onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                    )
                    AttachmentSheet(onDismiss = {}, onSelectAttachment = {}, onStartCallDemo = {})
                }
            }
        }
    }

    @Test
    fun screen11a_drawer_drag_30() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                DrawerHost(
                    isOpen = false, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    onSummaryClick = {}, onCreditsClick = {}, onDisplayClick = {}, onPrivacyClick = {},
                    onLanguageClick = {}, onSignOutClick = {}, dragProgressOverride = 0.30f
                ) {
                    ChatScreen(
                        state = MiriaUiState(browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                        onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                        onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                    )
                }
            }
        }
    }

    @Test
    fun screen11_drawer_mid_drag() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                DrawerHost(
                    isOpen = false, onOpenChange = {}, onQuestionCardClick = {}, onCharacterClick = {},
                    onSummaryClick = {}, onCreditsClick = {}, onDisplayClick = {}, onPrivacyClick = {},
                    onLanguageClick = {}, onSignOutClick = {}, dragProgressOverride = 0.50f
                ) {
                    ChatScreen(
                        state = MiriaUiState(browserMode = BrowserMode.None, messages = defaultIdleMessages()),
                        onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                        onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                        onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                    )
                }
            }
        }
    }

    @Test
    fun screen12_chat_ime_open() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        browserMode = BrowserMode.None,
                        messages = defaultIdleMessages(),
                        inputText = "Remind me at 6 PM"
                    ),
                    onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                    onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                    onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false,
                    simulatedImeBottom = 290.dp
                )
            }
        }
    }

    @Test
    fun screen13_font_settings_light() {
        paparazzi.snapshot {
            MiriaTheme(
                palette = MiriaPalettes.DawnMist,
                fontWeightSetting = MiriaFontWeightSetting.LIGHT
            ) {
                FontSettingsScreen(
                    selectedSetting = MiriaFontWeightSetting.LIGHT,
                    onSelectSetting = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen14_font_settings_bold() {
        paparazzi.snapshot {
            MiriaTheme(
                palette = MiriaPalettes.DawnMist,
                fontWeightSetting = MiriaFontWeightSetting.BOLD
            ) {
                FontSettingsScreen(
                    selectedSetting = MiriaFontWeightSetting.BOLD,
                    onSelectSetting = {},
                    onBack = {}
                )
            }
        }
    }

    @Test
    fun screen15_browser_working() {
        paparazzi.snapshot {
            MiriaTheme(palette = MiriaPalettes.DawnMist) {
                ChatScreen(
                    state = MiriaUiState(
                        browserMode = BrowserMode.Collapsed,
                        isBrowserWorking = true,
                        contextChipLabel = "Jeju Stay",
                        messages = browserWorkingMessages()
                    ),
                    onInputChange = {}, onPlusClick = {}, onMicOrSendClick = {},
                    onCharacterClick = {}, onStatusClick = {}, onExpandBrowser = {},
                    onCollapseBrowser = {}, onDismissContextChip = {}, animateNewMessages = false
                )
            }
        }
    }
}
