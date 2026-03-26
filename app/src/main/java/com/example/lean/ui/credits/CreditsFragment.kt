package com.example.lean.ui.credits

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R
import com.example.lean.data.local.prefs.FavoritesStore
import com.example.lean.data.repository.DraftsRepository
import com.example.lean.data.repository.ApplicationsRepository
import com.example.lean.domain.model.LoanType
import com.example.lean.ui.form.ApplicationFormActivity

class CreditsFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_credits, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val list = view.findViewById<RecyclerView>(R.id.credits_list)
        list.layoutManager = LinearLayoutManager(requireContext())
        val favoritesStore = FavoritesStore(requireContext())
        var favorites = favoritesStore.get()

        fun startNewOrTemplate(type: LoanType) {
            ApplicationsRepository(requireContext()).loadAll { list ->
                val last = list.filter { it.type == type }.maxByOrNull { it.updatedAt }
                if (last != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(getString(R.string.template_title))
                        .setMessage(getString(R.string.template_message))
                        .setPositiveButton(getString(R.string.template_use)) { _, _ ->
                            val intent = Intent(requireContext(), ApplicationFormActivity::class.java)
                            intent.putExtra(ApplicationFormActivity.EXTRA_LOAN_TYPE, type.name)
                            intent.putExtra(ApplicationFormActivity.EXTRA_TEMPLATE_ID, last.id)
                            startActivity(intent)
                        }
                        .setNegativeButton(getString(R.string.template_new)) { _, _ ->
                            val intent = Intent(requireContext(), ApplicationFormActivity::class.java)
                            intent.putExtra(ApplicationFormActivity.EXTRA_LOAN_TYPE, type.name)
                            startActivity(intent)
                        }
                        .show()
                } else {
                    val intent = Intent(requireContext(), ApplicationFormActivity::class.java)
                    intent.putExtra(ApplicationFormActivity.EXTRA_LOAN_TYPE, type.name)
                    startActivity(intent)
                }
            }
        }

        fun openForm(type: LoanType) {
            DraftsRepository(requireContext()).findByType(type.name) { draft ->
                if (draft != null) {
                    AlertDialog.Builder(requireContext())
                        .setTitle(getString(R.string.draft_found_title))
                        .setMessage(getString(R.string.draft_found_message))
                        .setPositiveButton(getString(R.string.draft_continue)) { _, _ ->
                            val intent = Intent(requireContext(), ApplicationFormActivity::class.java)
                            intent.putExtra(ApplicationFormActivity.EXTRA_LOAN_TYPE, type.name)
                            intent.putExtra(ApplicationFormActivity.EXTRA_DRAFT_ID, draft.application.id)
                            intent.putExtra(ApplicationFormActivity.EXTRA_DRAFT_STEP, draft.stepIndex)
                            startActivity(intent)
                        }
                        .setNegativeButton(getString(R.string.draft_new)) { _, _ ->
                            startNewOrTemplate(type)
                        }
                        .show()
                } else {
                    startNewOrTemplate(type)
                }
            }
        }

        fun ordered(types: List<LoanType>, favs: Set<String>): List<LoanType> {
            return types.sortedWith(compareByDescending<LoanType> { favs.contains(it.name) }.thenBy { it.ordinal })
        }

        val adapter = CreditsAdapter(
            items = ordered(LoanType.entries, favorites),
            favorites = favorites,
            onClick = { type -> openForm(type) },
            onLongClick = { type ->
                favorites = favoritesStore.toggle(type.name)
                list.adapter?.let { (it as? CreditsAdapter)?.updateFavorites(favorites) }
                list.adapter?.let { (it as? CreditsAdapter)?.updateItems(ordered(LoanType.entries, favorites)) }
            }
        )
        list.adapter = adapter
    }
}
