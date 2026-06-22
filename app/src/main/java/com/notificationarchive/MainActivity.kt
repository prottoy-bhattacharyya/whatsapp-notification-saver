package com.notificationarchive

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingDataAdapter
import androidx.paging.cachedIn
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.notificationarchive.data.entity.WhatsAppMessage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Main entry point for the application.
 *
 * Responsibilities:
 *   1. Check whether the user has granted Notification Access permission.
 *   2. If not, display an explanatory banner with a button to open system settings.
 *   3. Once granted, show a live-updating, paginated list of all captured WhatsApp
 *      messages via a Paging 3-backed RecyclerView adapter.
 *   4. Allow filtering by specific contacts via a dialog and active chip display.
 *
 * Uses [MutableStateFlow] to reactively switch between full list, search,
 * and contact-filtered [PagingSource] without recreating the Pager manually.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var permissionBanner: LinearLayout
    private lateinit var grantPermissionButton: Button
    private lateinit var headerLayout: LinearLayout
    private lateinit var messageCountText: TextView
    private lateinit var messageRecyclerView: RecyclerView
    private lateinit var emptyStateText: TextView
    private lateinit var searchContainer: LinearLayout
    private lateinit var searchEditText: EditText
    private lateinit var clearSearchButton: ImageButton
    private lateinit var filterContainer: LinearLayout
    private lateinit var filterButton: Button
    private lateinit var activeFilterChipGroup: ChipGroup

    private val adapter = MessagePagingAdapter()
    private var searchJob: Job? = null

    /**
     * Current search query as a StateFlow. Changing this value automatically
     * switches the Pager to use the search PagingSource instead of the full list.
     */
    private val searchQuery = MutableStateFlow("")

    /**
     * Currently selected sender names for filtering. Empty = show all messages.
     * Changing this value automatically switches the Pager.
     */
    private val selectedSenders = MutableStateFlow<Set<String>>(emptySet())

    // ──────────────────────────────────────────────────────────────────
    // Lifecycle
    // ──────────────────────────────────────────────────────────────────

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Bind views
        permissionBanner = findViewById(R.id.permissionBanner)
        grantPermissionButton = findViewById(R.id.grantPermissionButton)
        headerLayout = findViewById(R.id.headerLayout)
        messageCountText = findViewById(R.id.messageCountText)
        messageRecyclerView = findViewById(R.id.messageRecyclerView)
        emptyStateText = findViewById(R.id.emptyStateText)

        // Recycler view setup
        messageRecyclerView.layoutManager = LinearLayoutManager(this)
        messageRecyclerView.adapter = adapter

        // Search views
        searchContainer = findViewById(R.id.searchContainer)
        searchEditText = findViewById(R.id.searchEditText)
        clearSearchButton = findViewById(R.id.clearSearchButton)

        // Filter views
        filterContainer = findViewById(R.id.filterContainer)
        filterButton = findViewById(R.id.filterButton)
        activeFilterChipGroup = findViewById(R.id.activeFilterChipGroup)

        // Permission button click
        grantPermissionButton.setOnClickListener {
            openNotificationAccessSettings()
        }

        // Search input: debounce 300ms then emit to StateFlow
        searchEditText.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val query = s?.toString()?.trim() ?: ""
                clearSearchButton.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                debounceSearch(query)
            }
        })

        // Clear search button
        clearSearchButton.setOnClickListener {
            searchEditText.setText("")
        }

        // Handle keyboard search action
        searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) true else false
        }

        // Filter button opens the contact picker dialog
        filterButton.setOnClickListener {
            showContactFilterDialog()
        }

        // Start observing paged data
        observePagedMessages()

        // Observe total message count from DB (survives paging)
        observeMessageCount()
    }

    override fun onResume() {
        super.onResume()
        updatePermissionUI()
    }

    // ──────────────────────────────────────────────────────────────────
    // Permission management
    // ──────────────────────────────────────────────────────────────────

    private fun isNotificationListenerEnabled(): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(this)
        return enabledPackages.contains(packageName)
    }

    private fun updatePermissionUI() {
        val enabled = isNotificationListenerEnabled()
        if (enabled) {
            permissionBanner.visibility = View.GONE
            headerLayout.visibility = View.VISIBLE
            searchContainer.visibility = View.VISIBLE
            filterContainer.visibility = View.VISIBLE
            messageRecyclerView.visibility = View.VISIBLE
            emptyStateText.visibility = View.VISIBLE
        } else {
            permissionBanner.visibility = View.VISIBLE
            headerLayout.visibility = View.GONE
            searchContainer.visibility = View.GONE
            filterContainer.visibility = View.GONE
            messageRecyclerView.visibility = View.GONE
            emptyStateText.visibility = View.GONE
        }
    }

    private fun openNotificationAccessSettings() {
        try {
            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            startActivity(intent)
        } catch (e: Exception) {
            try {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
                startActivity(intent)
            } catch (e2: Exception) {
                Toast.makeText(
                    this,
                    "Please enable notification access manually in Settings",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────
    // Contact filter dialog
    // ──────────────────────────────────────────────────────────────────

    /**
     * Shows a dialog listing all distinct sender names from the database,
     * allowing the user to select one or more to filter the message list.
     */
    private fun showContactFilterDialog() {
        val dao = (application as NotificationArchiveApp).database.messageDao()

        lifecycleScope.launch {
            val senders = dao.getDistinctSendersOneShot()
            val currentlySelected = selectedSenders.value.toMutableSet()

            if (senders.isEmpty()) {
                Toast.makeText(this@MainActivity, getString(R.string.no_contacts), Toast.LENGTH_SHORT).show()
                return@launch
            }

            // Inflate dialog layout
            val dialogView = LayoutInflater.from(this@MainActivity)
                .inflate(R.layout.dialog_contact_filter, null)
            val dialogSearchEditText = dialogView.findViewById<EditText>(R.id.dialogSearchEditText)
            val contactListRecyclerView = dialogView.findViewById<RecyclerView>(R.id.contactListRecyclerView)

            // Set up the contact list adapter
            val contactAdapter = ContactFilterAdapter(senders, currentlySelected) { updatedSelected ->
                currentlySelected.clear()
                currentlySelected.addAll(updatedSelected)
            }
            contactListRecyclerView.layoutManager = LinearLayoutManager(this@MainActivity)
            contactListRecyclerView.adapter = contactAdapter

            // Dialog search filters the contact list
            dialogSearchEditText.addTextChangedListener(object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: android.text.Editable?) {
                    val query = s?.toString()?.trim() ?: ""
                    contactAdapter.filter(senders, query)
                }
            })

            // Build and show the dialog
            AlertDialog.Builder(this@MainActivity)
                .setView(dialogView)
                .setPositiveButton("Apply") { _, _ ->
                    selectedSenders.value = currentlySelected.toSet()
                    updateActiveFilterChips()
                }
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Clear All") { _, _ ->
                    selectedSenders.value = emptySet()
                    updateActiveFilterChips()
                }
                .show()
        }
    }

    /**
     * Updates the horizontal chip group showing currently active contact filters.
     */
    private fun updateActiveFilterChips() {
        activeFilterChipGroup.removeAllViews()
        val senders = selectedSenders.value

        if (senders.isEmpty()) return

        for (sender in senders) {
            val chip = Chip(this).apply {
                text = sender
                isCloseIconVisible = true
                setOnCloseIconClickListener {
                    val current = selectedSenders.value.toMutableSet()
                    current.remove(sender)
                    selectedSenders.value = current
                    updateActiveFilterChips()
                }
            }
            activeFilterChipGroup.addView(chip)
        }
    }

    // ──────────────────────────────────────────────────────────────────
    // Paging 3 data flow
    // ──────────────────────────────────────────────────────────────────

    /**
     * Observes both [searchQuery] and [selectedSenders] StateFlows and
     * switches the Pager between full list, search, and contact-filtered results.
     */
    private fun observePagedMessages() {
        val dao = (application as NotificationArchiveApp).database.messageDao()

        // Combine search + sender filter into a single pager flow
        val pagerFlow = searchQuery.flatMapLatest { query ->
            selectedSenders.flatMapLatest { senders ->
                Pager(
                    config = PagingConfig(
                        pageSize = 50,
                        prefetchDistance = 10,
                        enablePlaceholders = false
                    )
                ) {
                    when {
                        query.isNotBlank() && senders.isNotEmpty() ->
                            dao.searchMessagesBySendersPaged(query, senders.toList())
                        query.isNotBlank() ->
                            dao.searchMessagesPaged(query)
                        senders.isNotEmpty() ->
                            dao.getMessagesBySendersPaged(senders.toList())
                        else ->
                            dao.getAllMessagesPaged()
                    }
                }.flow
            }
        }.cachedIn(lifecycleScope)

        lifecycleScope.launch {
            pagerFlow.collectLatest { pagingData ->
                adapter.submitData(pagingData)
            }
        }

        // Update empty state on load state changes
        lifecycleScope.launch {
            adapter.loadStateFlow.collectLatest {
                updateEmptyState()
            }
        }
    }

    /**
     * Toggles the empty state text based on adapter item count.
     */
    private fun updateEmptyState() {
        val query = searchQuery.value
        val senders = selectedSenders.value
        val isEmpty = adapter.itemCount == 0

        emptyStateText.visibility = if (isEmpty) View.VISIBLE else View.GONE
        if (isEmpty && query.isNotBlank() && senders.isNotEmpty()) {
            emptyStateText.text = "No messages match \"$query\" from selected contacts"
        } else if (isEmpty && query.isNotBlank()) {
            emptyStateText.text = "No messages match \"$query\""
        } else if (isEmpty && senders.isNotEmpty()) {
            emptyStateText.text = "No messages from selected contacts"
        } else if (isEmpty) {
            emptyStateText.text = getString(R.string.no_messages)
        }
    }

    /**
     * Observes the message count from the database, accounting for both
     * search query and selected sender filters.
     */
    private fun observeMessageCount() {
        val dao = (application as NotificationArchiveApp).database.messageDao()
        lifecycleScope.launch {
            searchQuery.flatMapLatest { query ->
                selectedSenders.flatMapLatest { senders ->
                    when {
                        query.isNotBlank() && senders.isNotEmpty() ->
                            dao.getSearchMessageCountBySenders(query, senders.toList())
                                .map { count -> Triple(query, senders, count) }
                        query.isNotBlank() ->
                            dao.getSearchMessageCount(query)
                                .map { count -> Triple(query, emptySet<String>(), count) }
                        senders.isNotEmpty() ->
                            dao.getMessageCountBySenders(senders.toList())
                                .map { count -> Triple("", senders, count) }
                        else ->
                            dao.getMessageCount()
                                .map { count -> Triple("", emptySet<String>(), count) }
                    }
                }
            }.collectLatest { (query, senders, count) ->
                val parts = mutableListOf<String>()
                if (query.isNotBlank()) parts.add("\"$query\"")
                if (senders.isNotEmpty()) parts.add("${senders.size} contact(s)")
                val prefix = if (parts.isNotEmpty()) "${parts.joinToString(" + ")} " else ""
                messageCountText.text = "${prefix}$count messages"
            }
        }
    }

    // ──────────────────────────────────────────────────────────────────
    // Search
    // ──────────────────────────────────────────────────────────────────

    /**
     * Debounces search input by 300ms to avoid excessive DB queries
     * while the user is still typing, then emits to [searchQuery].
     */
    private fun debounceSearch(query: String) {
        searchJob?.cancel()
        searchJob = lifecycleScope.launch {
            delay(300)
            searchQuery.value = query
        }
    }

    // ──────────────────────────────────────────────────────────────────
    // Contact filter adapter
    // ──────────────────────────────────────────────────────────────────

    /**
     * Simple RecyclerView adapter for the contact filter dialog.
     * Shows a checkbox list of sender names with search filtering.
     */
    private class ContactFilterAdapter(
        private val allSenders: List<String>,
        private val selected: MutableSet<String>,
        private val onSelectionChanged: (Set<String>) -> Unit
    ) : RecyclerView.Adapter<ContactFilterAdapter.ViewHolder>() {

        private var filteredSenders = allSenders.toList()

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val checkBox: CheckBox = view.findViewById(R.id.contactCheckBox)
            val nameText: TextView = view.findViewById(R.id.contactNameText)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_contact_filter, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val sender = filteredSenders[position]
            holder.nameText.text = sender
            holder.checkBox.isChecked = selected.contains(sender)
            holder.itemView.setOnClickListener {
                if (selected.contains(sender)) {
                    selected.remove(sender)
                } else {
                    selected.add(sender)
                }
                holder.checkBox.isChecked = selected.contains(sender)
                onSelectionChanged(selected.toSet())
            }
        }

        override fun getItemCount(): Int = filteredSenders.size

        fun filter(senders: List<String>, query: String) {
            filteredSenders = if (query.isBlank()) {
                senders
            } else {
                senders.filter { it.contains(query, ignoreCase = true) }
            }
            notifyDataSetChanged()
        }
    }

    // ──────────────────────────────────────────────────────────────────
    // PagingDataAdapter
    // ──────────────────────────────────────────────────────────────────

    /**
     * PagingDataAdapter for efficient, incremental loading of messages.
     * Only visible + prefetched items are held in memory at any time.
     */
    private class MessagePagingAdapter :
        PagingDataAdapter<WhatsAppMessage, MessagePagingAdapter.ViewHolder>(DIFF_CALLBACK) {

        private val dateFormat = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val senderNameText: TextView = view.findViewById(R.id.senderNameText)
            val timestampText: TextView = view.findViewById(R.id.timestampText)
            val messageText: TextView = view.findViewById(R.id.messageText)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_message, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val message = getItem(position) ?: return
            holder.senderNameText.text = message.senderName
            holder.timestampText.text = dateFormat.format(Date(message.timestamp))
            holder.messageText.text = message.messageText
        }

        companion object {
            private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<WhatsAppMessage>() {
                override fun areItemsTheSame(
                    oldItem: WhatsAppMessage,
                    newItem: WhatsAppMessage
                ): Boolean = oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: WhatsAppMessage,
                    newItem: WhatsAppMessage
                ): Boolean = oldItem == newItem
            }
        }
    }
}
