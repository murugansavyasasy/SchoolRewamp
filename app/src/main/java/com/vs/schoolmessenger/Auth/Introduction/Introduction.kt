package com.vs.schoolmessenger.Auth.Introduction

import android.animation.ValueAnimator
import android.content.Intent
import android.view.animation.PathInterpolator
import com.vs.schoolmessenger.Utils.showWholeLogoForWhiteLabel
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.Country.CountryScreen
import com.vs.schoolmessenger.Auth.Introduction.Model.GetFeatureData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.NewFeaturesBinding

class Introduction : BaseActivity<NewFeaturesBinding>(), View.OnClickListener {

    override fun getViewBinding(): NewFeaturesBinding {
        return NewFeaturesBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private lateinit var adapter: OnboardingAdapter
    private lateinit var layoutDots: LinearLayout
    private var currentIndex = 0

    override fun setupViews() {
        super.setupViews()
        binding.imgIntroLogo.showWholeLogoForWhiteLabel()

        isToolBarPrimaryIntroduction(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )

        appViewModel = ViewModelProvider(this).get(App::class.java)
        appViewModel!!.init()
        appViewModel!!.getNewFeature!!.observe(this) { response ->
            Constant.hideLoading(this)
            if (response != null) {
                if (response.status) {
                    if (response.data.isNotEmpty()) {
                        setupOnboardingRecycler(response.data)
                    } else {
                        //if suppose api status is failed we directly go country list
                        RedirectCountryList()
                    }
                } else {
                    //if suppose api status is failed we directly go country list

                    RedirectCountryList()
                }
            } else {
                //if suppose api status is failed we directly go country list

                RedirectCountryList()
            }
        }

        getNewfeatures()
    }

    private fun getNewfeatures() {
        Constant.showLoading(this)
        appViewModel!!.isGetFeature()
    }


    private fun setupOnboardingRecycler(features: List<GetFeatureData>) {
        val recycler = binding.recyclerOnboarding
        layoutDots = binding.layoutDots
        adapter = OnboardingAdapter(features, this)
        recycler.adapter = adapter
        recycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        PagerSnapHelper().attachToRecyclerView(recycler)

        setupDots(features.size)
        updateDots(0)

        recycler.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(rv: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val pos =
                        (rv.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition()
                    if (pos != currentIndex) {
                        currentIndex = pos
                        updateDots(pos)
                        updateButtonText(pos)
                    }
                }
            }
        })

        binding.btnSkip.setOnClickListener {
            RedirectCountryList()
        }

        // Redesign: back arrow on pages 2+ goes one page back
        binding.imgPrevPage.setOnClickListener {
            if (currentIndex > 0) {
                val prevIndex = currentIndex - 1
                binding.recyclerOnboarding.smoothScrollToPosition(prevIndex)
                updateButtonText(prevIndex)
                updateDots(prevIndex)
                currentIndex = prevIndex
            }
        }

        binding.rytNext.setOnClickListener {
            if (currentIndex == adapter.itemCount - 1) {
                // Last page → Go to next screen
                RedirectCountryList()
            } else {
                //  Move to next page one by one
                val nextIndex = currentIndex + 1
                binding.recyclerOnboarding.smoothScrollToPosition(nextIndex)
                updateButtonText(nextIndex)
                updateDots(nextIndex)
                currentIndex = nextIndex
            }
        }

    }

    private fun updateButtonText(position: Int) {
        val isLastPage = position == adapter.itemCount - 1
        binding.btnNext.text =
            if (isLastPage) getString(R.string.let_s_go) else getString(R.string.next)
        binding.btnSkip.visibility = if (isLastPage) View.GONE else View.VISIBLE

    }
    // Redesign page indicator: bars hanging from a rail; the current page's bar is long and brand-coloured,
    // pages already seen are pale brand, pages ahead are grey
    private fun setupDots(count: Int) {
        layoutDots.removeAllViews()
        for (i in 0 until count) {
            val dot = View(this)
            val params = LinearLayout.LayoutParams((resources.getDimension(R.dimen.six)).toInt(), (resources.getDimension(R.dimen.eleven)).toInt())
            if (i < count - 1) params.marginEnd = (resources.getDimension(R.dimen.seven)).toInt()
            dot.layoutParams = params
            dot.background = ContextCompat.getDrawable(this, R.drawable.sc_chime_next)
            layoutDots.addView(dot)
        }
    }

    private fun updateDots(index: Int) {
        for (i in 0 until layoutDots.childCount) {
            val dot = layoutDots.getChildAt(i)
            dot.background = ContextCompat.getDrawable(
                this,
                when {
                    i == index -> R.drawable.sc_chime_active
                    i < index -> R.drawable.sc_chime_seen
                    else -> R.drawable.sc_chime_next
                }
            )
            // Bar height glides like the design: 360ms, cubic-bezier(.2,.8,.2,1)
            val target = resources.getDimensionPixelSize(if (i == index) R.dimen.twenty else R.dimen.eleven)
            if (dot.layoutParams.height != target) {
                ValueAnimator.ofInt(dot.layoutParams.height, target).apply {
                    duration = 360
                    interpolator = PathInterpolator(0.2f, 0.8f, 0.2f, 1f)
                    addUpdateListener { anim ->
                        dot.layoutParams = dot.layoutParams.apply { height = anim.animatedValue as Int }
                    }
                    start()
                }
            }
        }
        binding.imgPrevPage.visibility = if (index > 0) View.VISIBLE else View.GONE
        // Small dot under the current bar; the logo slides right to make room for the back arrow
        // translationX is physical (left/right): in RTL (Arabic) "towards the end" is to the left
        val towardsEnd = if (binding.root.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1f else 1f
        binding.viewChimeDot.animate().translationX(towardsEnd * index * resources.getDimension(R.dimen.thirteen))
            .setDuration(360).setInterpolator(PathInterpolator(0.2f, 0.8f, 0.2f, 1f)).start()
        binding.imgIntroLogo.animate().translationX(if (index > 0) towardsEnd * resources.getDimension(R.dimen.thirty_four) else 0f)
            .setDuration(300).setInterpolator(PathInterpolator(0.2f, 0.8f, 0.2f, 1f)).start()
    }

    fun RedirectCountryList() {
        SharedPreference.putIntroductionSkip(this@Introduction, true)
        startActivity(Intent(this@Introduction, CountryScreen::class.java))
        finish()
    }

    override fun onClick(v: View?) {}
}