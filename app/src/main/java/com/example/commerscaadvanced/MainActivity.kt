package com.example.commerscaadvanced
import com.example.commerscaadvanced.ui.theme.CommerScaTheme
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ai.client.generativeai.GenerativeModel
import kotlinx.coroutines.launch

// A data class to represent a single chat message.
data class ChatMessage(
    val text: String,
    val sender: Sender,
    val timestamp: String = System.currentTimeMillis().toString() // Basic timestamp
)

// An enum to differentiate between the user and the bot.
enum class Sender {
    USER, BOT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CommerScaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FinancialBotScreen()
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialBotScreen() {
    val messages = remember {
        mutableStateListOf(
            ChatMessage("Hello! I'm your personal financial advisor bot, powered by Gemini. How can I help you today?", Sender.BOT)
        )
    }
    var userInput by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current
    var isBotTyping by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    // CORRECTED: The generativeModel is now initialized in the correct scope.
    // The nested FinancialBotScreen function has been removed.
    val generativeModel = remember {
        GenerativeModel(
            modelName = "gemini-2.5-flash-preview-05-20",
            apiKey = BuildConfig.API_KEY
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF0F4F8)) // Light grey-blue background
    ) {
        TopAppBar(
            title = { Text("COMMERSCA", color = Color.White) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF004080)
            )
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            reverseLayout = true
        ) {
            items(messages.reversed()) { message ->
                // This will now resolve correctly.
                MessageBubble(message)
            }
        }

        if (isBotTyping) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFF004080)))
                Spacer(Modifier.width(8.dp))
                Text("Advisor is typing...")
            }
        }

        MessageInput(
            value = userInput,
            onValueChange = { userInput = it },
            onSend = {
                if (userInput.isNotBlank()) {
                    val userQuery = userInput
                    messages.add(ChatMessage(userQuery, Sender.USER))
                    userInput = ""
                    keyboardController?.hide()
                    isBotTyping = true

                    coroutineScope.launch {
                        try {
                            val response = generativeModel.generateContent(userQuery)
                            response.text?.let { botResponse ->
                                messages.add(ChatMessage(botResponse, Sender.BOT))
                            }
                        } catch (e: Exception) {
                            Log.e("GeminiAPI", "Error: ${e.message}")
                            messages.add(ChatMessage("Sorry, something went wrong. Please check your connection or API key.", Sender.BOT))
                        } finally {
                            isBotTyping = false
                        }
                    }
                }
            }
        )
    }
}

@Composable
fun MessageBubble(message: ChatMessage) {
    val isUser = message.sender == Sender.USER
    val bubbleColor = if (isUser) Color(0xFFD1E8FF) else Color.White
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = alignment
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Text(
                text = message.text,
                modifier = Modifier.padding(12.dp),
                fontSize = 16.sp,
                color = Color.Black
            )
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageInput(value: String, onValueChange: (String) -> Unit, onSend: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        elevation = CardDefaults.cardElevation(8.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("Ask a financial question...") },
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = Color(0xFF004080)
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() })
            )
            IconButton(onClick = onSend) {
                Icon(
                    painter = painterResource(id = android.R.drawable.ic_menu_send),
                    contentDescription = "Send Message",
                    tint = Color(0xFF004080)
                )
            }
        }
    }
}


@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    // It's good practice to wrap your preview in the theme
    CommerScaTheme {
        FinancialBotScreen()
    }
}