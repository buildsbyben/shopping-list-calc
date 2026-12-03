package io.github.buildsbyben.shoppinglistcalc

import android.app.AlertDialog
import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.KeyEvent
import android.view.DragEvent
import android.view.View
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.CheckBox
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView

import java.util.ArrayList
import java.util.Collections

class MainActivity : LocalizedActivity() {
    private companion object {
        const val PREFS = "shopping_calc"
    }
    private val items: ArrayList<ShoppingItem> = ArrayList()
    private lateinit var money: CurrencyFormat
    private lateinit var store: ShoppingListStore
    private lateinit var scroll: ScrollView
    private lateinit var scrollContent: LinearLayout
    private lateinit var list: LinearLayout
    private lateinit var subtotalView: TextView
    private lateinit var taxView: TextView
    private lateinit var totalView: TextView
    private lateinit var remainingView: TextView
    private lateinit var addButton: Button
    private lateinit var menuButton: Button
    private var quickEditor: AlertDialog? = null
    private var quickEditorInput: EditText? = null
    private var quickEditorKind: String? = null
    private var itemScrollAnimator: android.animation.ValueAnimator? = null
    private var firstResume = true
    private val saveHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var itemsSavePending = false
    private val pendingItemsSave = Runnable { flushItemsSave() }
    private var rebuilding: Boolean = false
    private var pendingItemFocus: Runnable? = null
    private var pendingItemScroll: Runnable? = null
    private var focusAfterRebuild: ShoppingItem? = null
    private var taxRate: Double = 0.0
    private var budget: Double = 0.0
    private var formattingPrice: Boolean = false
    private var quickCentsEntry: Boolean = false
    private var quickEntry: Boolean = false
    private var reordering: Boolean = false
    private var reorderItems: ArrayList<ShoppingItem>? = null
    private lateinit var weightUnit: String
    private var reorderAutoScrollDirection: Int = 0
    private val reorderAutoScroller = object : Runnable {
        override fun run() {
            if (!::scroll.isInitialized || reorderAutoScrollDirection == 0) {
                return
            }
            val before: Int = scroll.getScrollY()
            scroll.scrollBy(0, reorderAutoScrollDirection * dp(12))
            if (scroll.getScrollY() != before) {
                scroll.postDelayed(this, 16)
            }
        }
    }

    private var appearance = Appearance()
    private val palette get() = appearance.palette
    private val bg get() = palette.background
    private val inputBg get() = palette.input
    private val panelSoft get() = palette.control
    private val panelIcon get() = palette.controlText
    private val cardBg get() = palette.card
    private val completedCardBg get() = palette.completed
    private val text get() = palette.text
    private val muted get() = palette.muted
    private val danger get() = palette.danger
    private val accent get() = appearance.readableAccent

    override fun onCreate(savedInstanceState: Bundle?) {
        appearance = Appearance.read(getSharedPreferences(PREFS, MODE_PRIVATE))
        prepareAppearance(appearance)
        super.onCreate(savedInstanceState)
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        getWindow().setStatusBarColor(bg)
        getWindow().setNavigationBarColor(bg)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false)
        }
        store = ShoppingListStore(getSharedPreferences(PREFS, MODE_PRIVATE))
        load()
        buildUi()
        rebuildList()
        recalc()
        applyAppearanceBars(appearance)
        savedInstanceState?.getString("quick_editor")?.let { kind ->
            if (kind == "budget" || kind == "tax") showQuickEditor(kind, savedInstanceState.getString("quick_editor_text"))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        flushItemsSave()
        quickEditorKind?.let { outState.putString("quick_editor", it) }
        quickEditorInput?.let { outState.putString("quick_editor_text", it.text.toString()) }
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (firstResume) { firstResume = false; return }
        if (::store.isInitialized) {
            if (needsLanguageRefresh() || Appearance.read(getSharedPreferences(PREFS, MODE_PRIVATE)) != appearance) {
                recreate()
                return
            }
            load()
            if (::list.isInitialized) {
                rebuildList()
                recalc()
            }
        }
    }

    override fun onPause() {
        flushItemsSave()
        cancelItemMotion()
        cancelPendingItemCallbacks()
        stopReorderAutoScroll()
        super.onPause()
    }

    override fun onDestroy() {
        flushItemsSave()
        quickEditor?.dismiss()
        cancelItemMotion()
        cancelPendingItemCallbacks()
        stopReorderAutoScroll()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyAppearanceBars(appearance)
    }

    private fun cancelPendingItemCallbacks() {
        if (::scroll.isInitialized) {
            pendingItemFocus?.let { scroll.removeCallbacks(it) }
            pendingItemScroll?.let { scroll.removeCallbacks(it) }
        }
        pendingItemFocus = null
        pendingItemScroll = null
    }

    private fun isCurrentItemView(view: View): Boolean {
        if (isFinishing || isDestroyed || !view.isAttachedToWindow) return false
        var current: View? = view
        while (current != null) {
            if (current === list) return true
            current = current.parent as? View
        }
        return false
    }

    private fun buildUi() {
        val screen: LinearLayout = column()
        screen.setBackgroundColor(bg)

        val summary: LinearLayout = column()
        val summaryHorizontalPadding: Int = dp(14)
        val summaryTopPadding: Int = dp(8)
        val summaryBottomPadding: Int = dp(8)
        val contentHorizontalPadding: Int = dp(16)
        val contentTopPadding: Int = dp(12)
        val contentBottomPadding: Int = dp(24)
        summary.setPadding(summaryHorizontalPadding, summaryTopPadding, summaryHorizontalPadding, summaryBottomPadding)
        summary.setBackgroundColor(altBackground())
        screen.addView(summary, matchWrap(LinearLayout.LayoutParams(0, 0)))

        val totalLine: LinearLayout = row()
        totalLine.setGravity(Gravity.CENTER_VERTICAL)
        summary.addView(totalLine)

        val totalBox: LinearLayout = column()
        totalBox.addView(label(getString(R.string.total), 11, muted, false))
        totalView = label("\$0.00", 26, accent, true)
        totalBox.addView(totalView)
        totalLine.addView(totalBox, weightWrap(1f))

        val add: Button = button(getString(R.string.add_item), appearance.color, Appearance.onColor(appearance.color))
        totalLine.addView(add, LinearLayout.LayoutParams(dp(84), dp(ShoppingStyle.SUMMARY_ACTION_SIZE_DP)))
        addButton = add

        val menu: Button = button("⋮", panelSoft, panelIcon)
        menu.setTextSize(22f)
        val menuParams: LinearLayout.LayoutParams = LinearLayout.LayoutParams(
                dp(ShoppingStyle.SUMMARY_ACTION_SIZE_DP),
                dp(ShoppingStyle.SUMMARY_ACTION_SIZE_DP)
        )
        menuParams.leftMargin = dp(ShoppingStyle.FIELD_GAP_DP)
        totalLine.addView(menu, menuParams)
        menuButton = menu

        val summaryGrid: LinearLayout = row()
        summaryGrid.setGravity(Gravity.CENTER_VERTICAL)
        summary.addView(summaryGrid, matchWrap(top(6)))
        subtotalView = metric(summaryGrid, getString(R.string.subtotal))
        taxView = metric(summaryGrid, getString(R.string.tax), "tax")
        remainingView = metric(summaryGrid, getString(R.string.remaining), "budget")

        add.setOnClickListener({ v ->
            val item: ShoppingItem = ShoppingItem()
            item.order = nextOrder()
            item.qty = 1.0
            items.add(item)
            saveItems()
            focusAfterRebuild = item
            rebuildList()
            recalc()
         })
        menu.setOnClickListener({ v -> showActionsMenu(menu) })

        scroll = ScrollView(this)
        scroll.setFillViewport(true)
        scroll.setBackgroundColor(bg)
        scroll.setClipToPadding(false)
        scroll.setOnTouchListener { _, event ->
            if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN ||
                event.actionMasked == android.view.MotionEvent.ACTION_MOVE) {
                cancelPendingItemCallbacks()
                cancelItemMotion()
            }
            false
        }
        screen.addView(scroll, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0, 1f))

        scrollContent = column()
        scrollContent.setPadding(contentHorizontalPadding, contentTopPadding, contentHorizontalPadding, contentBottomPadding)
        scroll.addView(scrollContent)

        list = column()
        scrollContent.addView(list, matchWrap(LinearLayout.LayoutParams(0, 0)))

        screen.setOnApplyWindowInsetsListener(applyInsets@{ view, insets ->
            var statusTop: Int = 0
            var bottomInset: Int = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                statusTop = insets.getInsets(WindowInsets.Type.statusBars()).top
                val navBottom: Int = insets.getInsets(WindowInsets.Type.navigationBars()).bottom
                val imeBottom: Int = insets.getInsets(WindowInsets.Type.ime()).bottom
                bottomInset = maxOf(navBottom, imeBottom, insets.systemWindowInsetBottom)
            } else {
                statusTop = insets.getSystemWindowInsetTop()
                bottomInset = insets.getSystemWindowInsetBottom()
            }
            summary.setPadding(
                    summaryHorizontalPadding,
                    summaryTopPadding + statusTop,
                    summaryHorizontalPadding,
                    summaryBottomPadding
            )
            // Insets reduce the viewport itself, not just trailing list padding.
            // Otherwise a bottom card can be "visible" underneath the keyboard.
            val viewportChanged = screen.paddingBottom != bottomInset
            screen.setPadding(0, 0, 0, bottomInset)
            if (::scrollContent.isInitialized) {
                scrollContent.setPadding(contentHorizontalPadding, contentTopPadding,
                    contentHorizontalPadding, contentBottomPadding)
            }
            if (viewportChanged) {
                (currentFocus as? EditText)?.takeIf { isCurrentItemView(it) }?.let { scrollInputIntoView(it) }
            }
            return@applyInsets insets
         })

        setContentView(screen)
    }

    private fun showActionsMenu(anchor: View) {
        val popupStyle = when (appearance.theme) {
            "slate" -> R.style.PopupPalette_Slate
            "paper" -> R.style.PopupPalette_Paper
            "light" -> R.style.PopupPalette_Light
            else -> R.style.PopupPalette
        }
        val menu = PopupMenu(android.view.ContextThemeWrapper(this, popupStyle), anchor)
        val actions = listOf(R.string.settings, R.string.edit_list, R.string.reorder_items,
            R.string.saved_lists, R.string.clear_delete_list)
        actions.forEach { id -> menu.menu.add(0, id, 0, getString(id)) }
        menu.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.string.settings -> startActivity(Intent(this, SettingsActivity::class.java))
                R.string.edit_list -> showListViewDialog()
                R.string.reorder_items -> enterReorderMode()
                R.string.saved_lists -> showSavedListsMenu()
                R.string.clear_delete_list -> showClearDeleteListDialog()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        menu.show()
    }

    private fun AlertDialog.Builder.showColored(): AlertDialog = create().also { it.showColored() }

    private fun AlertDialog.showColored(): AlertDialog {
        show()
        // Keep the native dialog's outer insets when replacing its surface.
        val surfaceInsets = Rect()
        window?.decorView?.background?.getPadding(surfaceInsets)
        window?.setBackgroundDrawable(android.graphics.drawable.InsetDrawable(
            android.graphics.drawable.ColorDrawable(palette.background),
            surfaceInsets.left, surfaceInsets.top, surfaceInsets.right, surfaceInsets.bottom
        ))
        fun tint(view: View) {
            if (view is TextView) {
                view.setTextColor(if (view is Button) accent else text)
                view.setHintTextColor(muted)
                view.highlightColor = (accent and 0x00ffffff) or 0x66000000
            }
            if (view is EditText) {
                view.setBackgroundColor(inputBg)
                if (Build.VERSION.SDK_INT >= 29) {
                    view.textCursorDrawable = view.textCursorDrawable?.mutate()?.apply { setTint(accent) }
                    view.textSelectHandle?.mutate()?.let { it.setTint(accent); view.setTextSelectHandle(it) }
                    view.textSelectHandleLeft?.mutate()?.let { it.setTint(accent); view.setTextSelectHandleLeft(it) }
                    view.textSelectHandleRight?.mutate()?.let { it.setTint(accent); view.setTextSelectHandleRight(it) }
                }
            }
            if (view is android.widget.CompoundButton) view.buttonTintList = android.content.res.ColorStateList.valueOf(accent)
            if (view is android.view.ViewGroup) for (i in 0 until view.childCount) tint(view.getChildAt(i))
        }
        window?.decorView?.let { tint(it) }
        // Native list-choice rows can be created/recycled after show(), including on scroll.
        listView?.setOnHierarchyChangeListener(object : android.view.ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View?, child: View?) { child?.let { tint(it) } }
            override fun onChildViewRemoved(parent: View?, child: View?) {}
        })
        return this
    }

    private fun showClearDeleteListDialog() {
        AlertDialog.Builder(this)
                .setTitle(R.string.clear_delete_list)
                .setMessage(R.string.clear_delete_message)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.clear_values, { dialog, which -> clearList() })
                .setPositiveButton(R.string.delete_all, { dialog, which -> deleteList() })
                .showColored()
    }

    private fun showSavedListsMenu() {
        AlertDialog.Builder(this)
                .setTitle(R.string.saved_lists)
                .setItems(arrayOf(getString(R.string.save_current_list), getString(R.string.load_saved_list),
                    getString(R.string.edit_saved_list)), { dialog, which ->
                    if (which == 0) {
                        showSavedListPicker(SavedListAction.SAVE)
                    } else if (which == 1) {
                        showSavedListPicker(SavedListAction.LOAD)
                    } else {
                        showSavedListPicker(SavedListAction.EDIT)
                    }
                 })
                .setNegativeButton(R.string.cancel, null)
                .showColored()
    }

    private fun showSavedListPicker(action: SavedListAction) {
        val savedLists: ArrayList<ShoppingList> = store.readSavedShoppingLists()
        if (action == SavedListAction.SAVE) {
            showSaveCurrentListDialog(savedLists)
            return
        }
        if (savedLists.isEmpty() && action != SavedListAction.SAVE) {
            AlertDialog.Builder(this)
                    .setTitle(R.string.no_saved_lists)
                    .setMessage(R.string.no_saved_lists_message)
                    .setPositiveButton(R.string.ok, null)
                    .showColored()
            return
        }

        val choices: ArrayList<String> = ArrayList()
        for (savedList in savedLists) {
            choices.add(if (savedList.hasDetails) getString(R.string.saved_list_with_prices, savedList.name) else savedList.name)
        }
        val title = if (action == SavedListAction.LOAD) R.string.load_saved_list else R.string.edit_saved_list
        AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(choices.toTypedArray(), { dialog, which ->
                    val selected: ShoppingList = savedLists.get(which)
                    if (action == SavedListAction.LOAD) {
                        confirmLoadSavedList(selected)
                    } else {
                        showSavedListEditor(selected)
                    }
                 })
                .setNegativeButton(R.string.cancel, null)
                .showColored()
    }

    private fun showSaveCurrentListDialog(savedLists: ArrayList<ShoppingList>) {
        val nameInput: EditText = input(getString(R.string.new_saved_list_name), false)
        nameInput.setSingleLine(true)
        nameInput.setPadding(dp(12), dp(6), dp(12), dp(6))
        val wrap: LinearLayout = column()
        wrap.setPadding(dp(18), dp(8), dp(18), 0)
        wrap.addView(nameInput, dialogNameInputParams())

        var newListDetails = false
        val includeDetails = CheckBox(this).apply {
            setText(R.string.include_saved_details)
            setTextColor(this@MainActivity.text)
            setOnClickListener { newListDetails = isChecked }
        }
        wrap.addView(includeDetails, matchWrap(top(10)))
        val existingLabel: TextView = label(getString(R.string.overwrite_prompt), 13, muted, false)
        wrap.addView(existingLabel, matchWrap(top(14)))
        val savedListScroll: ScrollView = ScrollView(this)
        val savedListChoices: RadioGroup = RadioGroup(this)
        savedListChoices.setOrientation(LinearLayout.VERTICAL)
        for (i in 0 until savedLists.size) {
            val choice: RadioButton = RadioButton(this)
            choice.setId(i + 1)
            val savedList = savedLists[i]
            choice.setText(if (savedList.hasDetails) getString(R.string.saved_list_with_prices, savedList.name) else savedList.name)
            choice.setOnClickListener { includeDetails.isChecked = savedList.hasDetails }
            choice.setTextColor(text)
            choice.setTextSize(16f)
            choice.setPadding(0, dp(3), 0, dp(3))
            savedListChoices.addView(choice, matchWrap(LinearLayout.LayoutParams(0, 0)))
        }
        savedListScroll.addView(savedListChoices)
        val scrollParams: LinearLayout.LayoutParams = matchWrap(LinearLayout.LayoutParams(0, 0))
        scrollParams.height = dp(180)
        wrap.addView(savedListScroll, scrollParams)

        nameInput.addTextChangedListener(object : SimpleWatcher() {
            override fun afterTextChanged(s: Editable) {
                if (s.length > 0) {
                    savedListChoices.clearCheck()
                    includeDetails.isChecked = newListDetails
                }
            }
        })
        val dialog: AlertDialog = AlertDialog.Builder(this)
                .setTitle(R.string.save_current_list)
                .setMessage(R.string.save_current_list_message)
                .setView(wrap)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create()
        dialog.setOnShowListener({ d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(saveList@{ v ->
            val selectedId: Int = savedListChoices.getCheckedRadioButtonId()
            if (selectedId != -1) {
                dialog.dismiss()
                confirmOverwriteSavedList(savedLists[selectedId - 1].name, includeDetails.isChecked)
                return@saveList
            }
            val name: String = nameInput.getText().toString().trim { it <= ' ' }
            if (name.isEmpty()) {
                nameInput.setError(getString(R.string.enter_name_or_select))
                return@saveList
            }
            for (savedList in savedLists) {
                if (savedList.name.equals(name, ignoreCase = true)) {
                    dialog.dismiss()
                    confirmOverwriteSavedList(savedList.name, includeDetails.isChecked)
                    return@saveList
                }
            }
            savedLists.add(ShoppingList(name, currentSavedItems(), includeDetails.isChecked))
            store.saveShoppingLists(savedLists)
            dialog.dismiss()
         }) })
        dialog.showColored()
    }

    private fun confirmOverwriteSavedList(name: String, saveDetails: Boolean) {
        val message = if (saveDetails) R.string.replace_saved_list_details_message else R.string.replace_saved_list_message
        AlertDialog.Builder(this)
            .setTitle(R.string.replace_saved_list_title)
            .setMessage(getString(message, name))
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.replace) { _, _ ->
                val lists = store.readSavedShoppingLists()
                val index = lists.indexOfFirst { it.name.equals(name, ignoreCase = true) }
                val replacement = ShoppingList(name, currentSavedItems(), saveDetails)
                if (index >= 0) lists[index] = replacement else lists.add(replacement)
                store.saveShoppingLists(lists)
            }.showColored()
    }

    private fun confirmLoadSavedList(selected: ShoppingList) {
        AlertDialog.Builder(this)
                .setTitle(getString(R.string.use_saved_list_title, selected.name))
                .setMessage(if (selected.hasDetails)
                    R.string.load_saved_list_details_message else R.string.load_saved_list_message)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.add_to_current, { dialog, which -> addSavedListToCurrent(selected) })
                .setPositiveButton(R.string.replace_current, { dialog, which -> replaceCurrentWithSavedList(selected) })
                .showColored()
    }

    private fun addSavedListToCurrent(selected: ShoppingList) {
        for (saved in selected.items) {
            val item = saved.copy().apply { inCart = false }
            item.order = nextOrder()
            items.add(item)
        }
        saveItems()
        rebuildList()
        recalc()
    }

    private fun replaceCurrentWithSavedList(selected: ShoppingList) {
        items.clear()
        for (i in selected.items.indices) {
            val item = selected.items[i].copy().apply { inCart = false }
            item.order = (i + 1) * 10
            items.add(item)
        }
        saveItems()
        rebuildList()
        recalc()
    }

    private fun showSavedListEditor(selected: ShoppingList) {
        val nameInput: EditText = input(getString(R.string.saved_list_name), false)
        nameInput.setText(selected.name)
        nameInput.setSingleLine(true)
        nameInput.setPadding(dp(12), dp(6), dp(12), dp(6))
        val listInput: EditText = multilineListInput()
        listInput.setText(selected.items.joinToString("\n") { it.name })
        val wrap: LinearLayout = column()
        wrap.setPadding(dp(18), dp(8), dp(18), 0)
        wrap.addView(nameInput, dialogNameInputParams())
        wrap.addView(listInput, matchWrap(top(ShoppingStyle.FIELD_GAP_DP)))
        val dialog: AlertDialog = AlertDialog.Builder(this)
                .setMessage(if (selected.hasDetails) R.string.one_item_per_line_details else R.string.one_item_per_line_changes)
                .setView(wrap)
                .setNegativeButton(R.string.cancel, null)
                .setNeutralButton(R.string.delete, null)
                .setPositiveButton(R.string.save, null)
                .create()
        dialog.setOnShowListener({ d ->
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(saveEdits@{ v ->
                val name: String = nameInput.getText().toString().trim { it <= ' ' }
                if (name.isEmpty()) {
                    nameInput.setError(getString(R.string.enter_saved_list_name))
                    return@saveEdits
                }
                val savedLists: ArrayList<ShoppingList> = store.readSavedShoppingLists()
                for (savedList in savedLists) {
                    if (!savedList.name.equals(selected.name, ignoreCase = true) && savedList.name.equals(name, ignoreCase = true)) {
                        nameInput.setError(getString(R.string.duplicate_saved_list_name))
                        return@saveEdits
                    }
                }
                val updated = ShoppingList(name,
                    mergeSavedNames(selected.items, listInput.text.toString()), selected.hasDetails)
                val index = savedLists.indexOfFirst { it.name == selected.name }
                if (index >= 0) savedLists[index] = updated else savedLists.add(updated)
                store.saveShoppingLists(savedLists)
                dialog.dismiss()
             })
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener({ v -> confirmDeleteSavedList(selected.name, dialog) })
         })
        dialog.showColored()
    }

    private fun confirmDeleteSavedList(name: String, editorDialog: AlertDialog) {
        AlertDialog.Builder(this)
                .setTitle(R.string.delete_saved_list_title)
                .setMessage(getString(R.string.delete_saved_list_message, name))
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, { dialog, which ->
                    val savedLists: ArrayList<ShoppingList> = store.readSavedShoppingLists()
                    for (i in savedLists.size - 1 downTo 0) {
                        if (savedLists.get(i).name.equals(name)) {
                            savedLists.removeAt(i)
                        }
                    }
                    store.saveShoppingLists(savedLists)
                    editorDialog.dismiss()
                 })
                .showColored()
    }

    private fun currentSavedItems(): List<ShoppingItem> {
        sortItems()
        return items.filter { it.name.trim { c -> c <= ' ' }.isNotEmpty() }.map {
            it.copy().apply { name = name.trim { c -> c <= ' ' }; inCart = false }
        }
    }

    // Match occurrences by name only. Positional fallback can transfer a product's
    // price/weight to an unrelated inserted or renamed line. Never mutate the source.
    private fun mergeSavedNames(original: List<ShoppingItem>, raw: String): List<ShoppingItem> {
        val remaining = original.toMutableList()
        // Saved names are literal product names, not pasted bullet-list syntax.
        val names = raw.replace("\r\n", "\n").replace('\r', '\n').split('\n')
            .map { it.trim { c -> c <= ' ' } }.filter { it.isNotEmpty() }
        return names.mapIndexed { index, name ->
            val match = remaining.indexOfFirst { it.name == name }
            val item = if (match >= 0) remaining.removeAt(match).copy() else ShoppingItem()
            item.apply { this.name = name; order = (index + 1) * 10; inCart = false }
        }
    }

    private fun showListViewDialog() {
        val listInput: EditText = multilineListInput()
        listInput.setText(currentItemNameList())
        listInput.setSelection(listInput.getText().length)

        val wrap: LinearLayout = column()
        wrap.setPadding(dp(18), dp(8), dp(18), 0)
        wrap.addView(listInput, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ))

        val dialog: AlertDialog = AlertDialog.Builder(this)
                .setTitle(R.string.edit_list_title)
                .setView(wrap)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create()

        dialog.setOnShowListener({ d ->
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(accent)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener({ v ->
                applyListView(listInput.getText().toString())
                dialog.dismiss()
             })
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(muted)
            listInput.requestFocus()
            listInput.postDelayed({
                val imm: InputMethodManager? = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager?
                if (imm != null) {
                    imm.showSoftInput(listInput, InputMethodManager.SHOW_IMPLICIT)
                }
             }, 180)
         })

        dialog.showColored()
    }

    private fun enterReorderMode() {
        sortItems()
        reorderItems = ArrayList(items)
        reordering = true
        addButton.setText(R.string.save)
        addButton.setOnClickListener({ v -> exitReorderMode(true) })
        menuButton.setText(R.string.cancel)
        menuButton.setTextSize(12f)
        menuButton.setOnClickListener({ v -> exitReorderMode(false) })
        rebuildList()
    }

    private fun exitReorderMode(save: Boolean) {
        if (save && reorderItems != null) {
            for (i in 0 until reorderItems!!.size) {
                reorderItems!!.get(i).order = (i + 1) * 10
            }
            items.clear()
            items.addAll(reorderItems!!)
            saveItems()
        }
        reordering = false
        reorderItems = null
        addButton.setText(R.string.add_item)
        addButton.setOnClickListener({ v ->
            val item: ShoppingItem = ShoppingItem()
            item.order = nextOrder()
            item.qty = 1.0
            items.add(item)
            saveItems()
            focusAfterRebuild = item
            rebuildList()
            recalc()
         })
        menuButton.setText("⋮")
        menuButton.setTextSize(22f)
        menuButton.setOnClickListener({ v -> showActionsMenu(menuButton) })
        rebuildList()
        recalc()
    }

    private fun addReorderRow(rows: LinearLayout, reorderItems: ArrayList<ShoppingItem>, item: ShoppingItem) {
        val row: LinearLayout = row()
        row.setGravity(Gravity.CENTER_VERTICAL)
        row.setPadding(dp(10), dp(8), dp(6), dp(8))
        row.setBackgroundColor(cardBg)

        val details: LinearLayout = column()
        val name: TextView = label(item.name.ifEmpty { getString(R.string.unnamed_item) }, 16, text, true)
        details.addView(name)
        val quantity = if (item.byWeight) trimNumber(item.qty) + " " + weightUnit else getString(R.string.qty_inline, trimNumber(item.qty))
        details.addView(label(money.format(item.price) + " · " + quantity, 13, muted, false))
        row.addView(details, weightWrap(1f))

        val handle: TextView = label("☰", 27, panelIcon, false)
        handle.setGravity(Gravity.CENTER)
        row.contentDescription = getString(R.string.reorder_accessibility, item.name)
        handle.contentDescription = getString(R.string.reorder_accessibility_full, item.name)
        row.addView(handle, LinearLayout.LayoutParams(dp(48), dp(52)))
        rows.addView(row, matchWrap(bottom(ShoppingStyle.ITEM_CARD_GAP_DP)))

        val startDrag = View.OnLongClickListener({ v -> startReorderDrag(rows, row, item) })
        // The entire item is the drag target. Keep the same listener on the
        // handle too: a child view can receive the long-press before its row.
        row.setOnLongClickListener(startDrag)
        handle.setOnLongClickListener(startDrag)
        // A drag event is delivered to the view directly under the finger first.
        // Handle it here as well as on the list so crossing a row always updates
        // the insertion marker instead of leaving the drag stranded on that row.
        row.setOnDragListener({ v, event -> handleReorderDragEvent(
                rows, v, event, v.getTop()) })
    }

    private fun startReorderDrag(rows: LinearLayout, row: View, item: ShoppingItem): Boolean {
        val drag: ReorderDrag = ReorderDrag(row, item)
        drag.placeholder = reorderPlaceholder()
        val data: ClipData = ClipData.newPlainText("shopping-item", item.name)
        val shadow: View.DragShadowBuilder = View.DragShadowBuilder(row)
        val started: Boolean
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            started = row.startDragAndDrop(data, shadow, drag, 0)
        } else {
            started = row.startDrag(data, shadow, drag, 0)
        }
        // startDragAndDrop requires an attached source view.  The old code
        // removed it before starting, which could leave only empty markers.
        if (started) {
            val index: Int = rows.indexOfChild(row)
            rows.removeView(row)
            rows.addView(drag.placeholder, index)
        }
        return started
    }

    private fun updateReorderAutoScroll(target: View, event: DragEvent) {
        if (!::scroll.isInitialized) {
            return
        }
        val targetLocation: IntArray = IntArray(2)
        val scrollLocation: IntArray = IntArray(2)
        target.getLocationOnScreen(targetLocation)
        scroll.getLocationOnScreen(scrollLocation)
        val yInViewport: Float = targetLocation[1] + event.getY() - scrollLocation[1]
        val edge: Int = dp(56)
        val direction: Int = if (yInViewport < edge) -1 else if (yInViewport > scroll.getHeight() - edge) 1 else 0
        if (direction == reorderAutoScrollDirection) {
            return
        }
        reorderAutoScrollDirection = direction
        scroll.removeCallbacks(reorderAutoScroller)
        if (direction != 0) {
            scroll.post(reorderAutoScroller)
        }
    }

    private fun stopReorderAutoScroll() {
        reorderAutoScrollDirection = 0
        if (::scroll.isInitialized) {
            scroll.removeCallbacks(reorderAutoScroller)
        }
    }

    private fun reorderPlaceholder(): View {
        val placeholder: View = View(this)
        val outline: GradientDrawable = GradientDrawable()
        outline.setColor(Color.TRANSPARENT)
        outline.setStroke(dp(1), accent)
        placeholder.setBackground(outline)
        placeholder.setOnDragListener({ v, event -> handleReorderDragEvent(
                list, v, event, v.getTop()) })
        val params: LinearLayout.LayoutParams = matchWrap(bottom(ShoppingStyle.ITEM_CARD_GAP_DP))
        params.height = dp(68)
        placeholder.setLayoutParams(params)
        return placeholder
    }

    private fun wireReorderDragTarget(rows: LinearLayout, reorderItems: ArrayList<ShoppingItem>) {
        rows.setOnDragListener({ v, event -> handleReorderDragEvent(rows, rows, event, 0) })
    }

    private fun handleReorderDragEvent(rows: LinearLayout, target: View, event: DragEvent, targetTop: Int): Boolean {
        if (!(event.getLocalState() is ReorderDrag)) {
            return false
        }
        val drag: ReorderDrag = event.getLocalState() as ReorderDrag
        if (event.getAction() == DragEvent.ACTION_DRAG_STARTED) {
            return true
        }
        if (event.getAction() == DragEvent.ACTION_DRAG_LOCATION) {
            updateReorderAutoScroll(target, event)
            movePlaceholder(rows, drag.placeholder, targetTop + event.getY())
            return true
        }
        if (event.getAction() == DragEvent.ACTION_DROP) {
            stopReorderAutoScroll()
            if (drag.finished) {
                return true
            }
            val destination: Int = rows.indexOfChild(drag.placeholder) - 1
            rows.removeView(drag.placeholder)
            rows.addView(drag.row, destination + 1)
            reorderItems!!.remove(drag.item)
            reorderItems!!.add(destination, drag.item)
            drag.dropped = true
            drag.finished = true
            return true
        }
        if (event.getAction() == DragEvent.ACTION_DRAG_ENDED) {
            stopReorderAutoScroll()
            if (!drag.finished && drag.placeholder.parent === rows) {
                // Android is iterating its interested-child set during ENDED.
                // Adding a drag-aware row here mutates that set and crashes a
                // rejected drop (for example, over the totals/header area).
                drag.finished = true
                val staged = reorderItems
                rows.post {
                    // Save/Cancel, recreation or another rebuild may have
                    // replaced this hierarchy before the queued cleanup runs.
                    if (reordering && reorderItems === staged &&
                            drag.placeholder.parent === rows && drag.row.parent == null) {
                        val originalIndex = staged?.indexOf(drag.item) ?: -1
                        if (originalIndex >= 0) {
                            rows.removeView(drag.placeholder)
                            // A rejected drop must not change the staged order.
                            rows.addView(drag.row, originalIndex + 1)
                        }
                    }
                }
            }
            return true
        }
        return true
    }

    private fun movePlaceholder(rows: LinearLayout, placeholder: View, y: Float) {
        // Calculate the same insertion index as the placeholder-free list,
        // without detaching a view when its position has not changed.
        var target = 1
        for (i in 1 until rows.childCount) {
            val child = rows.getChildAt(i)
            if (child === placeholder) continue
            if (y < child.top + child.height / 2f) break
            target++
        }
        if (rows.indexOfChild(placeholder) == target) return
        rows.removeView(placeholder)
        rows.addView(placeholder, target.coerceAtMost(rows.childCount))
    }

    private fun rebuildList() {
        cancelItemMotion()
        cancelPendingItemCallbacks()
        rebuilding = true
        if (reordering) {
            rebuildReorderList()
            rebuilding = false
            return
        }
        sortItems()
        list.removeAllViews()
        val itemInputs: ArrayList<ItemInput> = ArrayList()

        if (items.isEmpty()) {
            val empty: TextView = label(getString(R.string.no_items), 16, muted, false)
            empty.setGravity(Gravity.CENTER)
            empty.setPadding(0, dp(24), 0, dp(24))
            list.addView(empty)
            rebuilding = false
            return
        }

        for (item in items) {
            if (item.inCart) {
                addCompletedItemCard(item)
                continue
            }

            val card: LinearLayout = column()
            card.setPadding(
                    dp(ShoppingStyle.ITEM_CARD_HORIZONTAL_PADDING_DP),
                    dp(ShoppingStyle.ITEM_CARD_VERTICAL_PADDING_DP),
                    dp(ShoppingStyle.ITEM_CARD_HORIZONTAL_PADDING_DP),
                    dp(ShoppingStyle.ITEM_CARD_VERTICAL_PADDING_DP)
            )
            card.setBackgroundColor(altBackground())
            list.addView(card, matchWrap(bottom(ShoppingStyle.ITEM_CARD_GAP_DP)))

            val topLine: LinearLayout = row()
            topLine.setGravity(Gravity.CENTER_VERTICAL)
            card.addView(topLine)

            val cart: Button = button("☐", cardBg, accent)
            cart.setTextSize(22f)
            topLine.addView(cart, LinearLayout.LayoutParams(
                    dp(ShoppingStyle.CONTROL_HEIGHT_DP),
                    dp(ShoppingStyle.CONTROL_HEIGHT_DP)
            ))

            val name: EditText = input(getString(R.string.item_hint), false)
            name.setText(item.name)
            val nameParams: LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, dp(ShoppingStyle.CONTROL_HEIGHT_DP), 1f)
            nameParams.leftMargin = dp(ShoppingStyle.FIELD_GAP_DP)
            topLine.addView(name, nameParams)
            itemInputs.add(ItemInput(item, name, 0))

            val delete: Button = button("×", cardBg, accent)
            delete.setTextSize(22f)
            val deleteParams: LinearLayout.LayoutParams = LinearLayout.LayoutParams(
                    dp(ShoppingStyle.CONTROL_HEIGHT_DP),
                    dp(ShoppingStyle.CONTROL_HEIGHT_DP)
            )
            deleteParams.leftMargin = dp(ShoppingStyle.FIELD_GAP_DP)
            topLine.addView(delete, deleteParams)

            val fields: LinearLayout = row()
            card.addView(fields, matchWrap(top(ShoppingStyle.FIELD_GAP_DP)))

            val blankPrice: Boolean = item.price == 0.0 && item.name.trim { it <= ' ' }.isEmpty() && !item.inCart
            val priceHint = when {
                blankPrice -> ""
                item.byWeight -> getString(R.string.price_per_unit, weightUnit)
                else -> getString(R.string.price_hint)
            }
            val price: EditText = input(priceHint, true)
            if (blankPrice) {
                price.setText(priceStartText())
            } else {
                price.setText(money.format(item.price))
            }
            if (!quickCentsEntry) {
                price.acceptCurrencyCharacters(money)
                price.limitCurrencyDecimals { money }
                price.setSelectAllOnFocus(true)
                price.tag = "direct-price"
            } else {
                price.tag = "quick-price"
                price.filters = price.filters + android.text.InputFilter { source, start, end, dest, dstart, dend ->
                    if (start == end) null else {
                        val candidate = dest.substring(0, dstart) + source.subSequence(start, end) + dest.substring(dend)
                        val digits = candidate.filter { it in '0'..'9' }
                        if (digits.isNotEmpty() && digits.toLongOrNull() == null) dest.subSequence(dstart, dend) else null
                    }
                }
                price.setOnClickListener { moveQuickPriceCaret(price) }
                price.setOnTouchListener { _, event ->
                    if (event.actionMasked == android.view.MotionEvent.ACTION_UP) {
                        price.post { if (price.hasFocus()) moveQuickPriceCaret(price) }
                    }
                    false
                }
            }
            fields.addView(inputBox(price), weightWrap(1f))
            itemInputs.add(ItemInput(item, price, 1))

            val weight: EditText?
            if (item.byWeight) {
                weight = input(getString(R.string.weight_hint), true)
                weight.setText(if (item.qty == 0.0) "" else trimNumber(item.qty))
                weight.filters = weight.filters + android.text.InputFilter { source, start, end, dest, dstart, dend ->
                    val candidate = dest.substring(0, dstart) + source.subSequence(start, end) + dest.substring(dend)
                    if (start != end && candidate.toDoubleOrNull()?.isFinite() == false) dest.subSequence(dstart, dend) else null
                }
                fields.addView(fieldBox(weightUnit, weight), weightWrap(1f, left(ShoppingStyle.FIELD_GAP_DP)))
                itemInputs.add(ItemInput(item, weight, 2))
            } else {
                if (item.qty < 1) {
                    item.qty = 1.0
                }
                weight = null
                fields.addView(quantityControl(item), weightWrap(1f, left(8)))
            }

            val mode: Button = button(if (item.byWeight) weightUnit else getString(R.string.qty), panelSoft, panelIcon)
            mode.setTextSize(12f)
            val modeParams: LinearLayout.LayoutParams = LinearLayout.LayoutParams(dp(52), dp(ShoppingStyle.CONTROL_HEIGHT_DP))
            modeParams.leftMargin = dp(ShoppingStyle.FIELD_GAP_DP)
            fields.addView(mode, modeParams)

            price.addTextChangedListener(object : SimpleWatcher() {
                override fun afterTextChanged(s: Editable) {
                    if (quickCentsEntry) {
                        formatMoneyAsCents(price)
                    }
                }
            })

            val watcher: SimpleWatcher = object : SimpleWatcher() {
                override fun afterTextChanged(s: Editable) {
                    if (rebuilding) {
                        return
                    }
                    item.name = name.getText().toString()
                    item.price = parseMoney(price, item.price)
                    if (item.byWeight && weight != null) {
                        item.qty = Math.max(0.0, parseDouble(weight, item.qty))
                    }
                    scheduleItemsSave()
                    recalc()
                }
            }
            name.addTextChangedListener(watcher)
            price.addTextChangedListener(watcher)
            if (weight != null) {
                weight.addTextChangedListener(watcher)
            }

            name.setOnFocusChangeListener({ v, hasFocus ->
                if (hasFocus) {
                    scrollInputIntoView(name)
                }
             })
            price.setOnFocusChangeListener({ v, hasFocus ->
                if (hasFocus) {
                    if (quickCentsEntry) moveQuickPriceCaret(price)
                    scrollInputIntoView(price)
                } else if (!quickCentsEntry) {
                    formatPriceInput(price)
                }
             })
            if (weight != null) {
                weight.setOnFocusChangeListener({ v, hasFocus ->
                    if (hasFocus) {
                        scrollInputIntoView(weight)
                    }
                 })
            }
            mode.setOnClickListener({ v ->
                item.byWeight = !item.byWeight
                if (item.byWeight) {
                    // A measured amount is intentionally unknown until entered.
                    item.qty = 0.0
                } else if (item.qty == 0.0) {
                    item.qty = 1.0
                }
                saveItems()
                rebuildList()
                recalc()
             })
            delete.setOnClickListener({ v ->
                items.remove(item)
                saveItems()
                rebuildList()
                recalc()
             })
            cart.setOnClickListener(completeItem@{ v ->
                item.name = name.getText().toString().trim { it <= ' ' }
                item.price = parseMoney(price, item.price)
                if (item.byWeight && weight != null) {
                    item.qty = Math.max(0.0, parseDouble(weight, item.qty))
                }
                if (!item.isReadyForCart(quickEntry)) {
                    if (item.name.isEmpty() && !quickEntry) {
                        name.setError(getString(R.string.add_item_name_error))
                    } else if (item.price <= 0) {
                        price.setError(getString(R.string.add_price_error))
                    } else if (item.byWeight && weight != null) {
                        weight.setError(getString(R.string.add_weight_error))
                    }
                    return@completeItem
                }
                item.inCart = true
                saveItems()
                rebuildList()
                recalc()
             })

            if (item === focusAfterRebuild) {
                focusAfterRebuild = null
                val focus: EditText = if (quickEntry) price else name
                val callback = Runnable {
                    pendingItemFocus = null
                    focusAndShowKeyboard(focus)
                }
                pendingItemFocus = callback
                scroll.postDelayed(callback, 120)
            }
        }

        wireItemFieldNavigation(itemInputs)

        rebuilding = false
    }

    private fun rebuildReorderList() {
        list.removeAllViews()
        list.addView(label(getString(R.string.reorder_instruction), 14, muted, false), matchWrap(bottom(8)))
        if (reorderItems == null || reorderItems!!.isEmpty()) {
            val empty: TextView = label(getString(R.string.no_items), 16, muted, false)
            empty.setGravity(Gravity.CENTER)
            empty.setPadding(0, dp(24), 0, dp(24))
            list.addView(empty)
            return
        }
        wireReorderDragTarget(list, reorderItems!!)
        for (item in reorderItems!!) {
            addReorderRow(list, reorderItems!!, item)
        }
    }

    private fun addCompletedItemCard(item: ShoppingItem) {
        val card: LinearLayout = column()
        card.setPadding(dp(10), dp(7), dp(10), dp(7))
        card.setBackgroundColor(completedCardBg)
        list.addView(card, matchWrap(bottom(8)))

        val line: LinearLayout = row()
        line.setGravity(Gravity.CENTER_VERTICAL)
        card.addView(line)

        val cart: Button = button("☑", completedCardBg, accent)
        cart.setTextSize(21f)
        line.addView(cart, LinearLayout.LayoutParams(
                dp(ShoppingStyle.COMPLETED_CONTROL_SIZE_DP),
                dp(ShoppingStyle.COMPLETED_CONTROL_SIZE_DP)
        ))

        val summary: TextView = label(item.name, 16, text, true)
        line.addView(summary, weightWrap(1f))

        val details: TextView = label(completedItemDetails(item), 13, muted, false)
        card.addView(details, matchWrap(top(1)))

        cart.setOnClickListener({ v ->
            item.inCart = false
            saveItems()
            focusAfterRebuild = item
            rebuildList()
            recalc()
         })
    }

    private fun completedItemDetails(item: ShoppingItem): String {
        if (item.byWeight) {
            return trimNumber(item.qty) + " " + weightUnit + " × " + money.format(item.price) + "/" + weightUnit + " = " +
                    money.format(item.price * item.qty)
        }
        return trimNumber(item.qty) + " × " + money.format(item.price) + " = " +
                money.format(item.price * item.qty)
    }

    private fun wireItemFieldNavigation(itemInputs: ArrayList<ItemInput>) {
        for (i in 0 until itemInputs.size) {
            val current: ItemInput = itemInputs.get(i)
            current.input.setImeOptions(EditorInfo.IME_ACTION_NEXT)
            val index: Int = i
            current.input.setOnEditorActionListener(nextField@{ v, actionId, event ->
                if (!isEnterAction(actionId, event)) {
                    return@nextField false
                }
                if (current.field == 1) {
                    formatPriceInput(current.input)
                    // Finishing the price on the final item always starts the next item.
                    // The saved new-item focus preference decides whether that item opens
                    // at its name or price field; quick cents only changes price formatting.
                    if (isLastIncompleteItem(current.item)) {
                        val item: ShoppingItem = addItemAfter(current.item)
                        focusAfterRebuild = item
                        rebuildList()
                        recalc()
                        return@nextField true
                    }
                }
                if (current.field == 2 && isLastIncompleteItem(current.item)) {
                    val item: ShoppingItem = addItemAfter(current.item)
                    focusAfterRebuild = item
                    rebuildList()
                    recalc()
                    return@nextField true
                }
                if (index < itemInputs.size - 1) {
                    focusAndShowKeyboard(itemInputs.get(index + 1).input)
                    return@nextField true
                }
                return@nextField true
             })
        }
    }

    private fun isLastIncompleteItem(candidate: ShoppingItem): Boolean {
        var last: ShoppingItem? = null
        for (item in items) {
            if (!item.inCart) {
                last = item
            }
        }
        return candidate === last
    }

    private fun addItemAfter(after: ShoppingItem): ShoppingItem {
        sortItems()
        val item: ShoppingItem = ShoppingItem()
        item.qty = 1.0
        val index: Int = items.indexOf(after)
        if (index < 0 || index >= items.size - 1) {
            items.add(item)
        } else {
            items.add(index + 1, item)
        }
        for (i in 0 until items.size) {
            items.get(i).order = (i + 1) * 10
        }
        saveItems()
        return item
    }

    private fun isEnterAction(actionId: Int, event: KeyEvent?): Boolean {
        if (actionId == EditorInfo.IME_ACTION_NEXT || actionId == EditorInfo.IME_ACTION_DONE) {
            return true
        }
        return event != null
                && event.getKeyCode() == KeyEvent.KEYCODE_ENTER
                && event.getAction() == KeyEvent.ACTION_UP
    }

    private fun recalc() {
        val totals: CartTotals = CartTotals.calculate(items, taxRate)
        subtotalView.setText(money.format(totals.subtotal))
        taxView.setText(money.format(totals.tax))
        totalView.setText(money.format(totals.total))
        remainingView.setText(if (budget > 0) money.format(budget - totals.total) else "--")
        remainingView.setTextColor(if (budget > 0 && budget - totals.total < 0) danger else text)
        (remainingView.parent as View).contentDescription = if (budget > 0) {
            getString(R.string.edit_budget_accessibility, money.format(budget), remainingView.text)
        } else {
            getString(R.string.edit_unset_budget_accessibility)
        }
        (taxView.parent as View).contentDescription = getString(
            R.string.edit_tax_accessibility, trimNumber(taxRate), taxView.text
        )
    }

    private fun metric(parent: LinearLayout, label: String, editor: String? = null): TextView {
        val box: LinearLayout = column()
        val value: TextView = label("\$0.00", 16, text, true)
        box.addView(label(label, 12, muted, false))
        box.addView(value)
        if (editor != null) {
            box.minimumHeight = dp(48)
            box.gravity = Gravity.CENTER_VERTICAL
            box.isFocusable = true
            box.setOnClickListener { showQuickEditor(editor) }
            val ripple = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
            if (ripple.resourceId != 0) box.foreground = getDrawable(ripple.resourceId)
            box.accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = "android.widget.Button"
                }
            }
        }
        parent.addView(box, weightWrap(1f))
        return value
    }

    private fun showQuickEditor(kind: String, restoredText: String? = null) {
        if (quickEditor != null) return
        cancelPendingItemCallbacks()
        cancelItemMotion()
        val editingBudget = kind == "budget"
        val title = if (editingBudget) R.string.total_budget else R.string.tax_rate
        val description = if (editingBudget) R.string.quick_budget_description else R.string.quick_tax_description
        val content = column().apply { setPadding(dp(24), dp(8), dp(24), 0) }
        content.addView(label(getString(description), 14, muted, false))
        val field = input(getString(title), false).apply {
            contentDescription = getString(title)
            isSaveEnabled = false
            minimumHeight = dp(48)
            setRawInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            setText(restoredText ?: if (editingBudget) { if (budget == 0.0) "" else money.format(budget) } else trimNumber(taxRate))
            if (editingBudget) showCurrencyWhileEditing { money }
            imeOptions = EditorInfo.IME_ACTION_DONE
            setSelectAllOnFocus(true)
        }
        content.addView(field, matchWrap(top(12)))
        val dialog = AlertDialog.Builder(this)
            .setTitle(title)
            .setView(content).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.save, null).create()
        quickEditor = dialog; quickEditorInput = field; quickEditorKind = kind
        dialog.setOnDismissListener { quickEditor = null; quickEditorInput = null; quickEditorKind = null }
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
        dialog.showColored()
        fun save() {
            var raw = field.text.toString().trim()
            if (editingBudget) {
                if (money.symbol.isNotEmpty()) raw = raw.replace(money.symbol, "")
                if (money.groupingSeparator != '\u0000') raw = raw.replace(money.groupingSeparator.toString(), "")
                raw = raw.replace(money.decimalSeparator, '.').trim()
            } else raw = raw.replace(',', '.')
            val amount = if (raw.isBlank()) 0.0 else raw.toDoubleOrNull()
            if (amount == null || !amount.isFinite() || amount < 0 || !amount.toFloat().isFinite()) {
                field.error = getString(if (editingBudget) R.string.invalid_budget else R.string.invalid_tax_rate)
                return
            }
            // Persist only these two settings; never rewrite items or templates.
            if (editingBudget) budget = amount else taxRate = amount
            saveSettings()
            taxRate = store.taxRate(); budget = store.budget()
            recalc()
            dialog.dismiss()
        }
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save() }
        field.setOnEditorActionListener { _, actionId, event ->
            if (isEnterAction(actionId, event)) { save(); true } else false
        }
        field.requestFocus()
    }

    private fun cancelItemMotion() {
        itemScrollAnimator?.cancel()
        itemScrollAnimator = null
    }

    private fun scrollCardIntoView(card: View) {
        if (!isCurrentItemView(card)) return
        itemScrollAnimator?.cancel()
        itemScrollAnimator = null
        val rect = Rect()
        card.getDrawingRect(rect)
        scroll.offsetDescendantRectToMyCoords(card, rect)
        val padding = dp(12)
        val desired = if (rect.height() <= scroll.height - padding * 2) rect.top - padding else rect.top
        val maxScroll = (scrollContent.height + scroll.paddingTop + scroll.paddingBottom - scroll.height).coerceAtLeast(0)
        val target = desired.coerceIn(0, maxScroll)
        val enabled = motionEnabled()
        if (!enabled || scroll.scrollY == target) {
            scroll.scrollTo(0, target)
            return
        }
        val animator = android.animation.ValueAnimator.ofInt(scroll.scrollY, target)
        itemScrollAnimator = animator
        animator.duration = 240
        animator.interpolator = android.view.animation.DecelerateInterpolator()
        animator.addUpdateListener { scroll.scrollTo(0, it.animatedValue as Int) }
        animator.addListener(object : android.animation.AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: android.animation.Animator) {
                if (itemScrollAnimator === animator) itemScrollAnimator = null
            }
        })
        animator.start()
    }

    private fun clearList() {
        for (item in items) {
            item.price = 0.0
            item.qty = 1.0
            item.inCart = false
        }
        saveItems()
        rebuildList()
        recalc()
    }

    private fun deleteList() {
        items.clear()
        saveItems()
        rebuildList()
        recalc()
    }

    private fun rebuildUi() {
        buildUi()
        rebuildList()
        recalc()
    }

    private fun field(label: String, input: EditText): LinearLayout {
        val wrap: LinearLayout = column()
        wrap.addView(label(label, 12, muted, false))
        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(ShoppingStyle.CONTROL_HEIGHT_DP)
        )
        params.topMargin = dp(4)
        wrap.addView(input, params)
        return wrap
    }

    private fun inputBox(input: EditText): LinearLayout {
        val wrap: LinearLayout = column()
        wrap.addView(input, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(ShoppingStyle.CONTROL_HEIGHT_DP)
        ))
        return wrap
    }

    private fun fieldBox(prefixText: String, input: EditText): LinearLayout {
        val wrap: LinearLayout = row()
        wrap.setGravity(Gravity.CENTER_VERTICAL)
        wrap.setPadding(dp(ShoppingStyle.INPUT_HORIZONTAL_PADDING_DP), 0, dp(ShoppingStyle.INPUT_HORIZONTAL_PADDING_DP), 0)
        wrap.setMinimumHeight(dp(ShoppingStyle.CONTROL_HEIGHT_DP))
        wrap.setBackgroundColor(inputBg)

        val prefix: TextView = label(prefixText + ":", 15, text, false)
        wrap.addView(prefix)

        input.setBackgroundColor(Color.TRANSPARENT)
        input.setPadding(dp(6), 0, 0, 0)
        wrap.addView(input, LinearLayout.LayoutParams(
                0,
                dp(ShoppingStyle.CONTROL_HEIGHT_DP), 1f))
        return wrap
    }

    private fun quantityControl(item: ShoppingItem): LinearLayout {
        val wrap: LinearLayout = row()
        wrap.setGravity(Gravity.CENTER_VERTICAL)
        wrap.setPadding(dp(3), 0, dp(3), 0)
        wrap.setMinimumHeight(dp(ShoppingStyle.CONTROL_HEIGHT_DP))
        wrap.setBackgroundColor(inputBg)

        val minus: Button = button("−", panelSoft, panelIcon)
        minus.setTextSize(20f)
        wrap.addView(minus, LinearLayout.LayoutParams(dp(30), dp(ShoppingStyle.CONTROL_HEIGHT_DP)))

        val value: TextView = label(getString(R.string.qty_value, trimNumber(item.qty)), 13, text, true)
        value.setGravity(Gravity.CENTER)
        value.setLines(2)
        wrap.addView(value, LinearLayout.LayoutParams(0, dp(ShoppingStyle.CONTROL_HEIGHT_DP), 1f))

        val plus: Button = button("+", panelSoft, panelIcon)
        plus.setTextSize(20f)
        wrap.addView(plus, LinearLayout.LayoutParams(dp(30), dp(ShoppingStyle.CONTROL_HEIGHT_DP)))

        minus.setEnabled(item.qty > 1)
        minus.setTextColor(if (minus.isEnabled()) panelIcon else muted)
        minus.setOnClickListener({ v ->
            if (item.qty > 1) {
                item.qty--
                value.text = getString(R.string.qty_value, trimNumber(item.qty))
                minus.setEnabled(item.qty > 1)
                minus.setTextColor(if (minus.isEnabled()) panelIcon else muted)
                saveItems()
                recalc()
            }
         })
        plus.setOnClickListener({ v ->
            item.qty++
            value.text = getString(R.string.qty_value, trimNumber(item.qty))
            minus.setEnabled(true)
            minus.setTextColor(panelIcon)
            saveItems()
            recalc()
         })
        return wrap
    }

    private fun input(hint: String, number: Boolean): EditText {
        val input: EditText = EditText(this)
        input.setHint(hint)
        input.setHintTextColor(palette.muted)
        input.setTextColor(text)
        input.setTextSize(16f)
        input.setSingleLine(true)
        input.setGravity(Gravity.CENTER_VERTICAL)
        input.setIncludeFontPadding(false)
        input.setPadding(dp(ShoppingStyle.INPUT_HORIZONTAL_PADDING_DP), 0, dp(ShoppingStyle.INPUT_HORIZONTAL_PADDING_DP), 0)
        input.setMinHeight(0)
        input.setMinimumHeight(0)
        input.setBackgroundColor(inputBg)
        if (number) {
            input.setInputType(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        }
        return input
    }

    private fun button(textValue: String, background: Int, foreground: Int): Button {
        val button: Button = Button(this)
        button.setText(textValue)
        button.setTextColor(foreground)
        button.setTextSize(14f)
        button.setAllCaps(false)
        button.setTypeface(Typeface.DEFAULT_BOLD)
        button.setGravity(Gravity.CENTER)
        button.setIncludeFontPadding(false)
        button.setPadding(0, 0, 0, 0)
        button.setMinHeight(0)
        button.setMinimumHeight(0)
        button.setMinWidth(0)
        button.setMinimumWidth(0)
        button.setBackgroundColor(background)
        return button
    }

    private fun focusAndShowKeyboard(input: EditText) {
        if (!isCurrentItemView(input)) return
        input.requestFocus()
        when (input.tag) {
            "direct-price" -> input.selectAll()
            "quick-price" -> moveQuickPriceCaret(input)
            else -> input.setSelection(input.length())
        }
        scrollInputIntoView(input)
        val imm: InputMethodManager? = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager?
        if (imm != null) {
            imm.showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        }
    }

    private fun scrollInputIntoView(input: EditText) {
        if (::scroll.isInitialized) {
            pendingItemScroll?.let { scroll.removeCallbacks(it) }
            val callback = Runnable {
                pendingItemScroll = null
                if (!isCurrentItemView(input)) return@Runnable
                val itemCard = itemCardFor(input)
                scrollCardIntoView(itemCard)
            }
            pendingItemScroll = callback
            scroll.postDelayed(callback, 260)
        }
    }

    private fun itemCardFor(input: View): View {
        var current: View = input
        while (current.getParent() is View && current.getParent() !== list) {
            current = current.getParent() as View
        }
        return current
    }

    private fun label(value: String, size: Int, color: Int, bold: Boolean): TextView {
        val label: TextView = TextView(this)
        label.setText(value)
        label.setTextColor(color)
        label.setTextSize(size.toFloat())
        label.setIncludeFontPadding(true)
        if (bold) {
            label.setTypeface(Typeface.DEFAULT_BOLD)
        }
        return label
    }

    private fun row(): LinearLayout {
        val row: LinearLayout = LinearLayout(this)
        row.setOrientation(LinearLayout.HORIZONTAL)
        return row
    }

    private fun column(): LinearLayout {
        val column: LinearLayout = LinearLayout(this)
        column.setOrientation(LinearLayout.VERTICAL)
        return column
    }

    private fun matchWrap(margins: LinearLayout.LayoutParams): LinearLayout.LayoutParams {
        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        )
        params.setMargins(margins.leftMargin, margins.topMargin, margins.rightMargin, margins.bottomMargin)
        return params
    }

    private fun dialogNameInputParams(): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(48)
        )
    }

    private fun weightWrap(weight: Float): LinearLayout.LayoutParams {
        return weightWrap(weight, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT))
    }

    private fun weightWrap(weight: Float, margins: LinearLayout.LayoutParams): LinearLayout.LayoutParams {
        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, weight)
        params.setMargins(margins.leftMargin, margins.topMargin, margins.rightMargin, margins.bottomMargin)
        return params
    }

    private fun top(value: Int): LinearLayout.LayoutParams {
        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, 0)
        params.topMargin = dp(value)
        return params
    }

    private fun bottom(value: Int): LinearLayout.LayoutParams {
        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, 0)
        params.bottomMargin = dp(value)
        return params
    }

    private fun left(value: Int): LinearLayout.LayoutParams {
        val params: LinearLayout.LayoutParams = LinearLayout.LayoutParams(0, 0)
        params.leftMargin = dp(value)
        return params
    }

    private fun dp(value: Int): Int {
        return (value * getResources().getDisplayMetrics().density + 0.5f).toInt()
    }

    private fun altBackground(): Int {
        return cardBg
    }

    private fun contrastFor(color: Int): Int {
        return Appearance.onColor(color)
    }

    private fun sortItems() {
        Collections.sort(items, compareItems@{ first, second ->
            if (first.inCart != second.inCart) {
                return@compareItems if (first.inCart) 1 else -1
            }
            return@compareItems Integer.compare(first.order, second.order)
         })
    }

    private fun applyListView(rawList: String) {
        sortItems()
        val originalItems: ArrayList<ShoppingItem> = ArrayList(items)
        val updatedItems: ArrayList<ShoppingItem> = ArrayList()
        val used: BooleanArray = BooleanArray(originalItems.size)
        val names: ArrayList<String> = cleanListNames(rawList)

        for (i in 0 until names.size) {
            val name: String = names.get(i)
            var item: ShoppingItem? = findUnusedItemByName(originalItems, used, name)
            if (item == null) {
                item = ShoppingItem()
                item.qty = 1.0
            }
            item.name = name
            item.order = (updatedItems.size + 1) * 10
            updatedItems.add(item)
        }

        items.clear()
        items.addAll(updatedItems)
        saveItems()
        rebuildList()
        recalc()
    }

    private fun findUnusedItemByName(originalItems: ArrayList<ShoppingItem>, used: BooleanArray, name: String): ShoppingItem? {
        for (i in 0 until originalItems.size) {
            val item: ShoppingItem = originalItems.get(i)
            if (!used[i] && item.name.equals(name)) {
                used[i] = true
                return item
            }
        }
        return null
    }

    private fun currentItemNameList(): String {
        sortItems()
        val builder: StringBuilder = StringBuilder()
        for (item in items) {
            if (builder.length > 0) {
                builder.append('\n')
            }
            builder.append(item.name)
        }
        return builder.toString()
    }

    private fun cleanListNames(rawList: String): ArrayList<String> {
        val names: ArrayList<String> = ArrayList()
        val lines: List<String> = rawList.replace('\r', '\n').split("\n")
        for (line in lines) {
            val name: String = cleanListItemName(line)
            if (!name.isEmpty()) {
                names.add(name)
            }
        }
        return names
    }

    private fun cleanListItemName(rawName: String): String {
        var name: String = rawName.trim { it <= ' ' }
        name = name.replace(Regex("^[\\u2022\\u2023\\u25E6\\u2043\\u2219*+-]\\s+"), "")
        name = name.replace(Regex("^\\d+[.)]\\s+"), "")
        name = name.replace(Regex("^\\[[ xX]\\]\\s+"), "")
        return name.trim { it <= ' ' }.replace(Regex("\\s+"), " ")
    }

    private fun nextOrder(): Int {
        var max: Int = 0
        for (item in items) {
            max = Math.max(max, item.order)
        }
        return max + 10
    }

    private fun multilineListInput(): EditText {
        val input: EditText = EditText(this)
        input.setHint(R.string.one_item_per_line)
        input.setHintTextColor(palette.muted)
        input.setTextColor(text)
        input.setTextSize(16f)
        input.setMinLines(8)
        input.setMaxLines(14)
        input.setGravity(Gravity.TOP or Gravity.START)
        input.setPadding(dp(12), dp(10), dp(12), dp(10))
        input.setBackgroundColor(inputBg)
        input.setSingleLine(false)
        input.setInputType(InputType.TYPE_CLASS_TEXT
                or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        return input
    }

    private fun saveSettings() {
        store.saveSettings(taxRate, budget)
    }

    private fun scheduleItemsSave() {
        itemsSavePending = true
        saveHandler.removeCallbacks(pendingItemsSave)
        saveHandler.postDelayed(pendingItemsSave, 250)
    }

    private fun flushItemsSave() {
        if (itemsSavePending) saveItems()
    }

    private fun saveItems() {
        saveHandler.removeCallbacks(pendingItemsSave)
        itemsSavePending = false
        store.saveItems(items)
    }

    private fun load() {
        taxRate = store.taxRate()
        budget = store.budget()
        money = store.currencyFormat()
        quickCentsEntry = store.quickCentsEntry()
        quickEntry = store.quickEntry()
        weightUnit = store.weightUnit()
        store.loadItems(items)
    }

    private fun parseDouble(input: EditText, fallback: Double): Double {
        try {
            val raw: String = input.getText().toString().trim { it <= ' ' }
            if (raw.isEmpty()) {
                return 0.0
            }
            return java.lang.Double.parseDouble(raw).takeIf { it.isFinite() } ?: fallback
        } catch (ex: NumberFormatException) {
            return fallback
        }
    }

    private fun parseMoney(input: EditText, fallback: Double): Double {
        val raw: String = input.getText().toString()
        if (priceHasNoAmount(input)) return 0.0
        return if (quickCentsEntry) money.parseQuick(raw, fallback) else money.parseDirect(raw, fallback)
    }

    private fun formatPriceInput(input: EditText) {
        if (priceHasNoAmount(input)) {
            if (!priceStartText().equals(input.getText().toString())) {
                input.setText(priceStartText())
            }
            return
        }
        val value: Double = parseMoney(input, 0.0)
        val formatted: String = money.format(value)
        if (!formatted.equals(input.getText().toString())) {
            input.setText(formatted)
            input.setSelection(input.getText().length)
        }
    }

    private fun priceStartText(): String {
        return money.symbol
    }

    private fun priceHasNoAmount(input: EditText): Boolean {
        val raw: String = input.getText().toString().replace(money.symbol, "").trim { it <= ' ' }
        return raw.replace(Regex("\\D"), "").isEmpty()
    }

    private fun moveQuickPriceCaret(input: EditText) {
        val lastDigit = input.text.indexOfLast { it.isDigit() }
        input.setSelection(if (lastDigit >= 0) lastDigit + 1 else input.length())
    }

    private fun formatMoneyAsCents(input: EditText) {
        if (formattingPrice) {
            return
        }
        val digits: String = input.getText().toString().replace(Regex("\\D"), "")
        var cents: Long = 0
        try {
            if (!digits.isEmpty()) {
                cents = java.lang.Long.parseLong(digits)
            }
        } catch (ignored: NumberFormatException) {
            // Keep the input usable if an unusually long number is pasted.
        }
        val formatted: String = if (digits.isEmpty()) priceStartText() else money.format(cents / Math.pow(10.0, money.fractionDigits.toDouble()))
        if (!formatted.equals(input.getText().toString())) {
            formattingPrice = true
            input.setText(formatted)
            moveQuickPriceCaret(input)
            formattingPrice = false
        }
    }

    private fun trimNumber(value: Double): String {
        if (value == Math.rint(value)) {
            return value.toLong().toString()
        }
        return value.toString()
    }

    private class ItemInput(val item: ShoppingItem, val input: EditText, val field: Int)

    private class ReorderDrag(val row: View, val item: ShoppingItem) {
        lateinit var placeholder: View
        var dropped = false
        var finished = false
    }

    private enum class SavedListAction {
        SAVE,
        LOAD,
        EDIT
    }

    private abstract class SimpleWatcher : TextWatcher {
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {
        }

        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {
        }
    }
}
