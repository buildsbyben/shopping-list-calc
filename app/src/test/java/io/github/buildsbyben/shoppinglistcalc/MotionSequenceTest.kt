package io.github.buildsbyben.shoppinglistcalc

import android.animation.ValueAnimator
import android.content.Context
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.*
import java.time.Duration
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[28])
@org.robolectric.annotation.LooperMode(org.robolectric.annotation.LooperMode.Mode.PAUSED)
class MotionSequenceTest {
    private val app get()=RuntimeEnvironment.getApplication()
    private val prefs get()=app.getSharedPreferences("shopping_calc",Context.MODE_PRIVATE)
    @Before fun seed() {
        org.robolectric.shadows.ShadowChoreographer.setPaused(true)
        ReflectionHelpers.setStaticField(ValueAnimator::class.java, "sDurationScale", 1f)
        prefs.edit().clear().commit()
        Settings.Global.putFloat(app.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,1f)
        ShoppingListStore(prefs).saveItems((1..30).map { i -> ShoppingItem().apply { name="Item $i";price=1.0;qty=1.0;order=i*10 } })
    }
    private fun views(v:View):List<View> = listOf(v)+if(v is ViewGroup)(0 until v.childCount).flatMap { views(v.getChildAt(it)) } else emptyList()
    private fun layout(v:View) {
        v.measure(View.MeasureSpec.makeMeasureSpec(1080,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1600,View.MeasureSpec.EXACTLY));v.layout(0,0,1080,1600)
    }
    private fun field(a:MainActivity,n:String)=ReflectionHelpers.getField<View>(a,n)
    private fun button(a:MainActivity,text:String)=views(a.window.decorView).filterIsInstance<Button>().first { it.text.toString()==text }


    @Test fun checkedItemStaysAtViewportAndPersistsImmediately() {
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        try {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            layout(a.window.decorView); button(a,"☐").performClick(); layout(a.window.decorView)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
            val loaded=arrayListOf<ShoppingItem>(); ShoppingListStore(prefs).loadItems(loaded)
            assertTrue(loaded.first { it.name=="Item 1" }.inCart)
            assertEquals(0,(field(a,"scroll") as ScrollView).scrollY)
            assertNull(ReflectionHelpers.getField<Any?>(a,"itemScrollAnimator"))
            assertTrue(views(a.window.decorView).all { it.alpha == 1f })
        } finally { c.pause().stop().destroy() }
    }

    @Test fun reopeningScrollsToEditableRowWithoutFadeAndPauseCancelsMotion() {
        val c=Robolectric.buildActivity(MainActivity::class.java).setup(); val a=c.get()
        try {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            layout(a.window.decorView);button(a,"☐").performClick();layout(a.window.decorView)
            val scroll=field(a,"scroll") as ScrollView
            scroll.scrollTo(0,5000); button(a,"☑").performClick(); layout(a.window.decorView)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
            val animator=ReflectionHelpers.getField<ValueAnimator?>(a,"itemScrollAnimator")
            animator?.end() // Android may already reveal the newly focused editor.
            assertTrue(scroll.scrollY < 5000)
            assertTrue(views(a.window.decorView).all { it.alpha == 1f })
            val loaded=arrayListOf<ShoppingItem>();ShoppingListStore(prefs).loadItems(loaded)
            assertFalse(loaded.first { it.name=="Item 1" }.inCart)
            c.pause();assertNull(ReflectionHelpers.getField<Any?>(a,"itemScrollAnimator"))
        } finally { c.stop().destroy() }
    }

    @Test fun disabledMotionStillReopensEditableRow() {
        Settings.Global.putFloat(app.contentResolver,Settings.Global.ANIMATOR_DURATION_SCALE,0f)
        val c=Robolectric.buildActivity(MainActivity::class.java).setup();val a=c.get()
        try {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(100))
            layout(a.window.decorView);button(a,"☐").performClick();layout(a.window.decorView)
            val scroll=field(a,"scroll") as ScrollView;scroll.scrollTo(0,5000)
            button(a,"☑").performClick();layout(a.window.decorView)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            assertTrue(scroll.scrollY < 5000)
            assertNull(ReflectionHelpers.getField<Any?>(a,"itemScrollAnimator"))
            assertTrue(views(a.window.decorView).all { it.alpha == 1f })
        } finally { c.pause().stop().destroy() }
    }
}
