package com.sara.assistant

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.widget.*
import android.graphics.Color
import android.view.ViewGroup
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private var speech: SpeechRecognizer? = null
    private lateinit var tts: TextToSpeech
    private lateinit var output: TextView
    private lateinit var input: EditText
    private lateinit var langSpinner: Spinner
    private var selectedLang = "en"
    private val bg = Color.rgb(6,16,31)
    private val cyan = Color.rgb(72,228,255)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(22,24,22,20); setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "S A R A"; textSize = 30f; setTextColor(cyan); gravity=Gravity.CENTER
        }
        val sub = TextView(this).apply {
            text = "Multilingual Emotion AI"; textSize=14f; setTextColor(Color.LTGRAY); gravity=Gravity.CENTER
        }
        langSpinner = Spinner(this)
        langSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item,
            listOf("English","বাংলা","हिन्दी"))
        langSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {}
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, pos: Int, id: Long) {
                selectedLang = listOf("en","bn","hi")[pos]
                updateVoiceLocale()
            }
        }
        val earth = TextView(this).apply {
            text = "🌍"; textSize=84f; gravity=Gravity.CENTER
        }
        output = TextView(this).apply {
            text = welcome(); textSize=17f; setTextColor(Color.WHITE); gravity=Gravity.CENTER
            setPadding(12,14,12,14)
        }
        input = EditText(this).apply {
            hint = "Type a command…"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY
            ); setSingleLine(false)
        }
        val row = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL }
        val send = Button(this).apply { text="Send"; setOnClickListener { handle(input.text.toString()); input.setText("") } }
        val mic = Button(this).apply { text="🎙️ Speak"; setOnClickListener { listen() } }
        row.addView(send, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,1f))
        row.addView(mic, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT,1f))
        val moods = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        listOf("Happy","Sad","Relax","Angry","Anxious","Sleep").forEach { mood ->
            val b=Button(this).apply { text=mood; textSize=10f; setOnClickListener { moodAction(mood.lowercase()) } }
            moods.addView(b)
        }
        root.addView(title); root.addView(sub)
        root.addView(langSpinner, LinearLayout.LayoutParams(-1,-2))
        root.addView(earth, LinearLayout.LayoutParams(-1,180))
        root.addView(output, LinearLayout.LayoutParams(-1,0,1f))
        root.addView(moods); root.addView(input); root.addView(row)
        setContentView(root)
        startService(Intent(this, AssistantService::class.java))
        requestAudioPermission()
    }
    private fun welcome() = when(selectedLang) {
        "bn" -> "হ্যালো! আমি সারা। আপনি কীভাবে অনুভব করছেন?"
        "hi" -> "नमस्ते! मैं SARA हूँ। आप कैसा महसूस कर रहे हैं?"
        else -> "Hello! I'm SARA. How are you feeling?"
    }
    override fun onInit(status: Int) { if(status == TextToSpeech.SUCCESS) updateVoiceLocale() }
    private fun updateVoiceLocale() {
        val locale = when(selectedLang) { "bn" -> Locale("bn","BD"); "hi" -> Locale("hi","IN"); else -> Locale.US }
        val result = tts.setLanguage(locale)
        tts.setSpeechRate(0.92f); tts.setPitch(1.0f)
        // TTS may fall back if the selected language voice is not installed.
    }
    private fun requestAudioPermission() {
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 101)
    }
    private fun listen() {
        if(!SpeechRecognizer.isRecognitionAvailable(this)) { respond(msg("speechUnavailable")); return }
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED) { requestAudioPermission(); return }
        speech?.destroy()
        speech = SpeechRecognizer.createSpeechRecognizer(this)
        speech?.setRecognitionListener(object: RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { output.text=msg("listening") }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) { output.text=msg("speechError") }
            override fun onResults(results: Bundle?) {
                val words=results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if(words.isNotBlank()) handle(words)
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent=Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, when(selectedLang){"bn"->"bn-BD";"hi"->"hi-IN";else->"en-US"})
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PROMPT, msg("prompt"))
        }
        try { speech?.startListening(intent) } catch(e: Exception) { respond(msg("speechError")) }
    }
    private fun handle(raw: String) {
        val text=raw.lowercase(Locale.ROOT)
        output.text="You: $raw\n\n"+msg("thinking")
        when {
            containsAny(text, "sad","মন খারাপ","দুঃখ","उदास","दुखी") -> moodAction("sad")
            containsAny(text, "happy","খুশি","আনন্দ","खुश","मज़ा") -> moodAction("happy")
            containsAny(text, "relax","শান্ত","আরাম","आराम","शांत") -> moodAction("relax")
            containsAny(text, "angry","রাগ","गुस्सा") -> moodAction("angry")
            containsAny(text, "anxious","দুশ্চিন্তা","চিন্তা","चिंता") -> moodAction("anxious")
            containsAny(text, "sleep","ঘুম","नींद") -> moodAction("sleep")
            containsAny(text, "timer","টাইমার","टाइमर") -> respond(msg("timer"))
            containsAny(text, "time","সময়","সময়","समय") -> respond(java.text.SimpleDateFormat("hh:mm a", Locale.getDefault()).format(java.util.Date()))
            containsAny(text, "music","song","গান","संगीत","गाना") -> openMusic(text)
            else -> respond(msg("fallback"))
        }
    }
    private fun containsAny(s:String,vararg terms:String)=terms.any{s.contains(it)}
    private fun moodAction(m:String) {
        val answer=when(m) {
            "sad"->msg("sad"); "happy"->msg("happy"); "relax"->msg("relax")
            "angry"->msg("angry"); "anxious"->msg("anxious"); else->msg("sleep")
        }
        respond(answer)
        if(m=="sad"||m=="happy"||m=="relax"||m=="sleep") openMusic(m)
    }
    private fun openMusic(query:String) {
        val term=when(query){"sad"->"gentle sad music";"happy"->"happy upbeat music";"relax"->"relaxing music";"sleep"->"sleep ambient music";else->query}
        val intent=Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/results?search_query="+android.net.Uri.encode(term)))
        try { startActivity(intent) } catch(e:Exception) { }
    }
    private fun respond(text:String) { output.text=text; try{tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"SARA")}catch(_:Exception){} }
    private fun msg(key:String):String {
        val map=mapOf(
            "en" to mapOf("speechUnavailable" to "Speech recognition is unavailable on this device. Use text input.","listening" to "Listening…","speechError" to "Speech recognition error. Try text input or check language services.","prompt" to "Speak to SARA","thinking" to "Processing your request…","timer" to "Timer command received. A timer feature can be added in the next build.","sad" to "I'm sorry you're feeling low. Want to talk, or would gentle music help?","happy" to "Lovely! Want upbeat music or a cheerful chat?","relax" to "Let's breathe slowly: in for 4 seconds, out for 6.","angry" to "Let's pause and breathe. Want to tell me what happened?","anxious" to "I'm here to listen. Would talking or calming music help?","sleep" to "You may need rest. Soft music and a sleep timer may help.","fallback" to "I can respond to basic offline commands for mood, music, time and relaxation. Advanced AI chat requires an online AI connection."),
            "bn" to mapOf("speechUnavailable" to "ভয়েস শনাক্তকরণ পাওয়া যাচ্ছে না। লিখে কমান্ড দিন।","listening" to "শুনছি…","speechError" to "ভয়েস শনাক্ত করতে সমস্যা। লিখে চেষ্টা করুন বা ভাষা সেটিং পরীক্ষা করুন।","prompt" to "সারাকে বলুন","thinking" to "আপনার কমান্ড বুঝছি…","timer" to "টাইমার কমান্ড পেয়েছি। পরবর্তী সংস্করণে পূর্ণ টাইমার যুক্ত হবে।","sad" to "আপনার মন খারাপ শুনে খারাপ লাগছে। কথা বলবেন, নাকি শান্ত গান শুনবেন?","happy" to "দারুণ! আনন্দের গান শুনবেন, নাকি গল্প করব?","relax" to "ধীরে শ্বাস নিন: ৪ সেকেন্ডে নিন, ৬ সেকেন্ডে ছাড়ুন।","angry" to "একটু থামি ও ধীরে শ্বাস নিই। কী হয়েছে বলতে চান?","anxious" to "আমি শুনছি। কথা বলবেন, নাকি শান্ত গান শুনবেন?","sleep" to "আপনার বিশ্রাম দরকার হতে পারে। শান্ত গান শুনতে পারেন।","fallback" to "আমি সাধারণ অফলাইন মুড, গান, সময় ও শান্ত হওয়ার কমান্ড বুঝি। উন্নত AI চ্যাটের জন্য অনলাইন AI সংযোগ লাগবে।"),
            "hi" to mapOf("speechUnavailable" to "वॉइस पहचान उपलब्ध नहीं। कृपया लिखकर कमांड दें।","listening" to "सुन रही हूँ…","speechError" to "वॉइस पहचान में समस्या। लिखकर कोशिश करें या भाषा सेटिंग जांचें।","prompt" to "SARA से बोलें","thinking" to "आपकी बात समझ रही हूँ…","timer" to "टाइमर कमांड मिली। अगले संस्करण में पूर्ण टाइमर जोड़ा जाएगा।","sad" to "आप उदास हैं, सुनकर दुख हुआ। बात करना चाहेंगे या शांत संगीत सुनें?","happy" to "बहुत अच्छा! खुश संगीत सुनें या बात करें?","relax" to "धीरे सांस लें: 4 सेकंड अंदर, 6 सेकंड बाहर।","angry" to "थोड़ा रुकें और धीरे सांस लें। बताना चाहेंगे क्या हुआ?","anxious" to "मैं सुन रही हूँ। बात करना अच्छा लगेगा या शांत संगीत?","sleep" to "आपको आराम की जरूरत हो सकती है। शांत संगीत मदद कर सकता है।","fallback" to "मैं सरल ऑफ़लाइन मूड, संगीत, समय और रिलैक्स कमांड समझती हूँ। बेहतर AI चैट के लिए ऑनलाइन AI कनेक्शन चाहिए।")
        )
        return map[selectedLang]?.get(key) ?: map["en"]!!.get(key) ?: key
    }
    override fun onDestroy() { speech?.destroy(); tts.stop(); tts.shutdown(); super.onDestroy() }
}
