package com.example.lean.ui.form

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.lean.R

class FormStepFragment : Fragment() {
    private lateinit var viewModel: FormViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_form_step, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(requireActivity())[FormViewModel::class.java]
        val list = view.findViewById<RecyclerView>(R.id.fields_list)
        val stepIndex = requireArguments().getInt(ARG_STEP_INDEX)
        val fields = viewModel.fieldsForStep(stepIndex)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = FormStepAdapter(viewModel.loanType, fields, viewModel)
    }

    companion object {
        private const val ARG_STEP_INDEX = "arg_step_index"

        fun newInstance(stepIndex: Int): FormStepFragment = FormStepFragment().apply {
            arguments = Bundle().apply {
                putInt(ARG_STEP_INDEX, stepIndex)
            }
        }
    }
}
