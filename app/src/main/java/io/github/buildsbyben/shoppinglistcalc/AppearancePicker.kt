package io.github.buildsbyben.shoppinglistcalc

import android.app.Activity
import android.graphics.Color
import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import java.util.Locale

/** Native controls only: no bundled color-picker library, fonts or artwork. */
internal class AppearanceEditor(private val activity: Activity, initial: Appearance) {
    private var choice = initial
    private lateinit var hex: EditText
    private lateinit var restoreAction: (Appearance, String) -> Unit
    private lateinit var customControls: LinearLayout
    private lateinit var customToggle: Button
    val customExpanded get() = customControls.visibility == View.VISIBLE
    fun setCustomExpanded(expanded: Boolean) {
        customControls.visibility = if (expanded) View.VISIBLE else View.GONE
        customToggle.text = activity.getString(R.string.appearance_custom_color, if (expanded) "▴" else "▾")
    }
    val view: LinearLayout
    val draft get() = choice
    val rawHex get() = hex.text.toString()

    fun restore(value: Appearance, raw: String) = restoreAction(value, raw)
    fun selection(): Appearance? {
        if (!rawHex.trim().removePrefix("#").matches(Regex("[0-9a-fA-F]{6}"))) {
            setCustomExpanded(true)
            hex.error = activity.getString(R.string.appearance_hex_error)
            hex.requestFocus()
            return null
        }
        return choice
    }

    init { with(activity) {
    fun dp(n: Int)=(n*resources.displayMetrics.density+.5f).toInt()
    var syncing=false
    val content=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(0,0,0,dp(8)) }
    view = content
    fun label(value:String)=TextView(this).apply { text=value; textSize=14f; setPadding(0,dp(8),0,dp(4)); content.addView(this) }
    val sample=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL; setPadding(dp(12),dp(12),dp(12),dp(12)) }
    val previewLabel=TextView(this).apply { setText(R.string.appearance_preview_title); textSize=12f }
    val previewNote=TextView(this).apply { setText(R.string.appearance_preview_note); textSize=13f; setPadding(0,dp(8),0,0) }
    val sampleTitle=TextView(this).apply { setText(R.string.appearance_sample_title); textSize=18f }
    val sampleText=TextView(this).apply { setText(R.string.appearance_sample_text); textSize=14f; setPadding(0,dp(6),0,dp(6)) }
    val sampleButton=Button(this).apply { setText(R.string.appearance_sample_button); isClickable=false }
    sample.addView(previewLabel);sample.addView(sampleTitle);sample.addView(sampleText);sample.addView(sampleButton);sample.addView(previewNote)
    content.addView(sample)
    label(getString(R.string.appearance_theme))
    val themes=Spinner(this).apply {
        contentDescription=getString(R.string.appearance_theme)
        adapter=ArrayAdapter(activity, android.R.layout.simple_spinner_dropdown_item, Appearance.nameResources.map { getString(it) })
        setSelection(Appearance.ids.indexOf(choice.theme))
        minimumHeight=dp(48)
    }
    content.addView(themes)
    label(getString(R.string.appearance_accent))
    val swatches=LinearLayout(this)
    val presets=listOf(0xff7dd3fc,0xffa78bfa,0xfff472b6,0xfffb923c,0xfffacc15,0xff4ade80)
    val presetDescriptions = listOf(
        R.string.appearance_blue_accent, R.string.appearance_purple_accent,
        R.string.appearance_pink_accent, R.string.appearance_orange_accent,
        R.string.appearance_yellow_accent, R.string.appearance_green_accent
    )
    hex=EditText(this).apply { hint="#RRGGBB"; contentDescription=getString(R.string.appearance_hex_accent); setSingleLine(true); inputType=android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS }
    val sliders=ArrayList<SeekBar>()
    val sliderLabels=ArrayList<TextView>()
    val channelNames = listOf(R.string.appearance_red, R.string.appearance_green, R.string.appearance_blue).map { getString(it) }
    val channelDescriptions = listOf(R.string.appearance_red_channel, R.string.appearance_green_channel, R.string.appearance_blue_channel)
    fun update() {
        syncing=true
        val p=choice.palette
        sample.background=android.graphics.drawable.GradientDrawable().apply {
            setColor(p.background);setStroke(dp(1),p.muted);cornerRadius=dp(8).toFloat()
        }
        previewLabel.setTextColor(p.muted);previewNote.setTextColor(p.text)
        sampleTitle.setTextColor(p.accent(choice.color));sampleText.setTextColor(p.text)
        sampleButton.setBackgroundColor(choice.color);sampleButton.setTextColor(Appearance.onColor(choice.color))
        hex.setText(String.format(Locale.ROOT,"#%06X",choice.color and 0xffffff));hex.error=null
        val channels=listOf(Color.red(choice.color),Color.green(choice.color),Color.blue(choice.color))
        sliders.forEachIndexed { index, slider ->
            slider.progress = channels[index]
            sliderLabels[index].text = getString(R.string.appearance_channel_value, channelNames[index], channels[index])
        }
        syncing=false
    }
    presets.forEachIndexed { i,c ->
        val b=Button(this).apply {
            text="●";contentDescription=getString(presetDescriptions[i]);setTextColor(Appearance.onColor(c.toInt()));setBackgroundTintList(ColorStateList.valueOf(c.toInt()))
            setPadding(0,0,0,0);minimumWidth=0;minimumHeight=dp(48)
            setOnClickListener { choice=choice.copy(color=c.toInt());update() }
        }
        swatches.addView(b,LinearLayout.LayoutParams(0,dp(48),1f))
    }
    content.addView(swatches)
    customToggle=Button(this).apply { isAllCaps=false; setOnClickListener { setCustomExpanded(!customExpanded) } }
    content.addView(customToggle)
    customControls=LinearLayout(this).apply { orientation=LinearLayout.VERTICAL }
    content.addView(customControls)
    setCustomExpanded(false)
    customControls.addView(hex)
    for (i in channelNames.indices) {
        val name=channelNames[i]
        sliderLabels.add(TextView(this).apply { text=name; textSize=14f; customControls.addView(this) })
        val slider=SeekBar(this).apply { max=255;contentDescription=getString(channelDescriptions[i]);minimumHeight=dp(40) }
        sliders.add(slider);customControls.addView(slider,LinearLayout.LayoutParams(-1,dp(48)))
        slider.setOnSeekBarChangeListener(object:SeekBar.OnSeekBarChangeListener {
            override fun onStartTrackingTouch(s:SeekBar) {}
            override fun onStopTrackingTouch(s:SeekBar) {}
            override fun onProgressChanged(s:SeekBar,value:Int,fromUser:Boolean) {
                if(!syncing && fromUser) { choice=choice.copy(color=Color.rgb(sliders[0].progress,sliders[1].progress,sliders[2].progress));update() }
            }
        })
    }
    customControls.addView(TextView(this).apply { setText(R.string.appearance_custom_color_note); textSize=14f })
    themes.onItemSelectedListener=object:AdapterView.OnItemSelectedListener {
        override fun onNothingSelected(parent:AdapterView<*>?) {}
        override fun onItemSelected(parent:AdapterView<*>?,view:View?,position:Int,id:Long) { if (choice.theme != Appearance.ids[position]) { choice=choice.copy(theme=Appearance.ids[position]);update() } }
    }
    hex.addTextChangedListener(object:TextWatcher {
        override fun beforeTextChanged(s:CharSequence?,start:Int,count:Int,after:Int) {}
        override fun onTextChanged(s:CharSequence?,start:Int,before:Int,count:Int) {}
        override fun afterTextChanged(s:Editable?) {
            if(syncing) return
            val value=s.toString().trim().removePrefix("#")
            if(value.matches(Regex("[0-9a-fA-F]{6}"))) {
                val selection=hex.selectionStart
                choice=choice.copy(color=Color.parseColor("#"+value));update();hex.setSelection(selection.coerceIn(0,hex.length()))
            }
        }
    })
    update()
    restoreAction = { value, raw -> choice=value;themes.setSelection(Appearance.ids.indexOf(value.theme));update();hex.setText(raw) }
    customControls.addView(Button(this).apply {
        setText(R.string.appearance_reset_colors)
        setOnClickListener { choice=Appearance();themes.setSelection(0);update() }
    })
    } }
}
