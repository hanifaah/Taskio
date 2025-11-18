package com.hanifah.taskio.onboarding

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.hanifah.taskio.R

class OnBoardingAdapter(private val screens: List<OnBoardingItem>) :
    RecyclerView.Adapter<OnBoardingAdapter.OnboardingViewHolder>() {

    inner class OnboardingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val img = view.findViewById<ImageView>(R.id.jalan)
        val desc = view.findViewById<TextView>(R.id.tvOnBoarding)
        val btn = view.findViewById<Button>(R.id.btnStart)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OnboardingViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.on_boarding, parent, false)
        return OnboardingViewHolder(view)
    }

    override fun onBindViewHolder(holder: OnboardingViewHolder, position: Int) {
        val item = screens[position]
        holder.img.setImageResource(item.imageRes)

        // Show button only on last page
        holder.btn.visibility = if (position == screens.lastIndex) View.VISIBLE else View.GONE
        holder.btn.setOnClickListener {
            // move to next screen
        }
    }

    override fun getItemCount(): Int = screens.size
}
