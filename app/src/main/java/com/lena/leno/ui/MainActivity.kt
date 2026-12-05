package com.lena.leno //wird im Playstore genutzt um unsere App zu identifizieren

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

class MainActivity : AppCompatActivity() {

    private lateinit var viewPager: ViewPager2
    private lateinit var tabLayout: TabLayout

    override fun onCreate(savedInstanceState: Bundle?) {

        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Views aus dem Layout holen
        viewPager = findViewById(R.id.viewPager)
        tabLayout = findViewById(R.id.tabLayout)

        // Fragmente vorbereiten
        val fragmentList = listOf(
            //EmailFragment(),
            CalendarFragment(),
            TodoFragment()
        )

        //val tabTitles = listOf("E-Mail", "Kalender", "To-Do")
        val tabTitles = listOf("Kalender", "To-Do")

        // ViewPager Adapter setzen
        viewPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = fragmentList.size
            override fun createFragment(position: Int): Fragment = fragmentList[position]
        }

        // 🚫 Swipen deaktivieren: viewPager.isUserInputEnabled = false

        //Kalender soll am Anfang geöffnet sein -> Jetzt eingentlich unnötig, aber als ich das E-Mail Tab noch hatte
        viewPager.currentItem = 0

        // Tabs mit ViewPager verbinden
        TabLayoutMediator(tabLayout, viewPager) { tab, position ->
            tab.text = tabTitles[position]
        }.attach()

        //Es soll schwieriger Sein zwischen den Tabs hin und her zu swipen
        viewPager.reduceSwipeSensitivity(4)

    }

    // Extension-Funktion für ViewPager2
    private fun ViewPager2.reduceSwipeSensitivity(factor: Int = 4) {
        try {
            val recyclerViewField = ViewPager2::class.java.getDeclaredField("mRecyclerView")
            recyclerViewField.isAccessible = true
            val recyclerView = recyclerViewField.get(this) as RecyclerView
            val touchSlopField = RecyclerView::class.java.getDeclaredField("mTouchSlop")
            touchSlopField.isAccessible = true
            val touchSlop = touchSlopField.get(recyclerView) as Int
            touchSlopField.set(recyclerView, touchSlop * factor)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}