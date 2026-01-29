package com.example.rudrakshamala

import android.app.Application
import android.content.Context
import android.os.Bundle
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.room.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

// ==========================================
// 1. DATA LAYER (Room Database & Entity)
// ==========================================

@Entity(tableName = "daily_history")
data class DailyHistory(
    @PrimaryKey val date: String, // Format: YYYY-MM-DD
    val totalCount: Int
)

@Dao
interface HistoryDao {
    @Query("SELECT * FROM daily_history ORDER BY date DESC LIMIT 7")
    fun getLast7Days(): Flow<List<DailyHistory>>

    @Query("SELECT * FROM daily_history WHERE date = :today LIMIT 1")
    suspend fun getTodayCount(today: String): DailyHistory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(history: DailyHistory)
}

@Database(entities = [DailyHistory::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "mala_db")
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }
    }
}

// ==========================================
// 2. VIEWMODEL (Logic & State)
// ==========================================

class MalaViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("mala_prefs", Context.MODE_PRIVATE)
    private val dao = AppDatabase.getDatabase(application).historyDao()

    private val _currentCount = MutableStateFlow(0)
    val currentCount = _currentCount.asStateFlow()

    private val _targetCount = MutableStateFlow(108)
    val targetCount = _targetCount.asStateFlow()

    private val _history = MutableStateFlow<List<DailyHistory>>(emptyList())
    val history = _history.asStateFlow()

    init {
        // Recover state from accidental shutdown
        _currentCount.value = prefs.getInt("saved_count", 0)
        _targetCount.value = prefs.getInt("saved_target", 108)
        loadHistory()
    }

    fun incrementCount() {
        val newCount = _currentCount.value + 1
        _currentCount.value = newCount
        
        // Instant Save
        prefs.edit().putInt("saved_count", newCount).apply()
        
        // Update History
        updateDailyHistory(1)
    }

    fun resetCount() {
        _currentCount.value = 0
        prefs.edit().putInt("saved_count", 0).apply()
    }

    fun setTarget(newTarget: Int) {
        _targetCount.value = newTarget
        prefs.edit().putInt("saved_target", newTarget).apply()
    }

    private fun updateDailyHistory(increment: Int) {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val currentRecord = dao.getTodayCount(today)
            val newTotal = (currentRecord?.totalCount ?: 0) + increment
            dao.insertOrUpdate(DailyHistory(today, newTotal))
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            dao.getLast7Days().collect { list ->
                _history.value = list
            }
        }
    }
}

// ==========================================
// 3. UI LAYER (Jetpack Compose)
// ==========================================

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MalaScreen()
            }
        }
    }
}

@Composable
fun MalaScreen(viewModel: MalaViewModel = viewModel()) {
    val count by viewModel.currentCount.collectAsState()
    val target by viewModel.targetCount.collectAsState()
    val history by viewModel.history.collectAsState()
    
    val view = LocalView.current 
    var showDialog by remember { mutableStateOf(false) }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Set Target Count") },
            text = {
                Column {
                    Button(onClick = { viewModel.setTarget(27); showDialog = false }) { Text("27") }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { viewModel.setTarget(54); showDialog = false }) { Text("54") }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { viewModel.setTarget(108); showDialog = false }) { Text("108") }
                }
            },
            confirmButton = { TextButton(onClick = { showDialog = false }) { Text("Close") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFFF3E0))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Rudraksha Mala", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5D4037))
            OutlinedButton(onClick = { showDialog = true }) {
                Text("Target: $target")
            }
        }

        // THE BEAD
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(320.dp)
                .clip(CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null 
                ) {
                    viewModel.incrementCount()
                    if ((count + 1) % target == 0) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    } else {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF8D6E63), Color(0xFF5D4037), Color(0xFF3E2723))
                    )
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(text = "$count", fontSize = 90.sp, color = Color.White, fontWeight = FontWeight.Bold)
                Text(text = "/ $target", fontSize = 24.sp, color = Color.White.copy(alpha = 0.8f))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Button(
                onClick = { viewModel.resetCount() },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5D4037)),
                modifier = Modifier.fillMaxWidth(0.6f)
            ) {
                Text("Reset Counter")
            }
            
            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Last 7 Days", fontWeight = FontWeight.Bold, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    if (history.isEmpty()) {
                        Text("Start chanting to see history here.", color = Color.LightGray)
                    } else {
                        history.forEach { 
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(it.date)
                                Text("${it.totalCount}", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
