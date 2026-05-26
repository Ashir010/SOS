package com.safeguard.app

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.safeguard.app.adapters.HistoryAdapter
import com.safeguard.app.databinding.ActivityHistoryBinding
import com.safeguard.app.helpers.SupabaseManager
import kotlinx.coroutines.launch

/**
 * Screen displaying SOS event history with pull-to-refresh.
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var adapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSwipeRefresh()
        loadHistory()
    }

    private fun setupToolbar() {
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        adapter = HistoryAdapter()
        binding.rvHistory.layoutManager = LinearLayoutManager(this)
        binding.rvHistory.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.primary_red)
        binding.swipeRefresh.setOnRefreshListener {
            loadHistory()
        }
    }

    /**
     * Load SOS history from Supabase.
     */
    private fun loadHistory() {
        lifecycleScope.launch {
            try {
                val history = SupabaseManager.getSOSHistory(SupabaseManager.DEMO_USER_ID)
                adapter.submitList(history)

                binding.emptyState.visibility = if (history.isEmpty()) View.VISIBLE else View.GONE
                binding.swipeRefresh.visibility = if (history.isEmpty()) View.GONE else View.VISIBLE
            } catch (e: Exception) {
                Toast.makeText(this@HistoryActivity, R.string.error_generic, Toast.LENGTH_SHORT).show()
            } finally {
                binding.swipeRefresh.isRefreshing = false
            }
        }
    }
}
