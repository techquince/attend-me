package com.techquince.payrollapplication.fragment

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.techquince.payrollapplication.R
import com.techquince.payrollapplication.activity.AnnouncementsActivity
import com.techquince.payrollapplication.activity.EmployeeProfileActivity
import com.techquince.payrollapplication.activity.FaceRegistrationActivity
import com.techquince.payrollapplication.activity.FaceVerifyDemoActivity
import com.techquince.payrollapplication.activity.LanguageSelectionActivity
import com.techquince.payrollapplication.activity.PayslipListActivity
import com.techquince.payrollapplication.activity.ShiftScheduleActivity
import com.techquince.payrollapplication.database.AppDatabase
import com.techquince.payrollapplication.database.FaceRegistrationEntity
import com.techquince.payrollapplication.databinding.FragmentProfileBinding
import com.techquince.payrollapplication.utils.AppCustomDialog
import com.techquince.payrollapplication.utils.PreferenceManager

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var prefManager: PreferenceManager
    private var currentRegistration: FaceRegistrationEntity? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefManager = PreferenceManager(requireContext())
        updateCurrentLanguageLabel()
        observeFaceRegistrationStatus()
        setupClickListeners()
    }
    override fun onResume() {
        super.onResume()
        updateCurrentLanguageLabel()
    }

    private fun updateCurrentLanguageLabel() {
        binding.tvCurrentLanguage.text = when (prefManager.getLanguageCode()) {
            "hi" -> "हिंदी"
            "gu" -> "ગુજરાતી"
            "mr" -> "मराठी"
            else -> "English (Default)"
        }
    }

    private fun observeFaceRegistrationStatus() {
        val empId = prefManager.getEmployeeId()
        AppDatabase.getInstance(requireContext()).attendanceDao()
            .observeFaceRegistration(empId)
            .observe(viewLifecycleOwner) { reg ->
                currentRegistration = reg
                when {
                    reg == null || reg.deletedAt != 0L -> {
                        binding.tvProfileFaceStatus.text = "Not Registered"
                        binding.tvProfileFaceStatus.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.brand_primary)
                        )
                        binding.tvFaceRegSubtitle.text = "Tap to register your face template"
                    }
                    reg.approvalStatus == "PENDING_APPROVAL" -> {
                        binding.tvProfileFaceStatus.text = "Pending Approval"
                        binding.tvProfileFaceStatus.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.leave_pending)
                        )
                        binding.tvFaceRegSubtitle.text = "Submitted • Waiting for HR/Admin approval"
                    }
                    reg.approvalStatus == "APPROVED" -> {
                        binding.tvProfileFaceStatus.text = "Approved"
                        binding.tvProfileFaceStatus.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.leave_approved)
                        )
                        binding.tvFaceRegSubtitle.text = "Verified & locked • Contact HR to reset"
                    }
                    reg.approvalStatus == "REJECTED" -> {
                        binding.tvProfileFaceStatus.text = "Rejected"
                        binding.tvProfileFaceStatus.setTextColor(
                            ContextCompat.getColor(requireContext(), R.color.leave_rejected)
                        )
                        binding.tvFaceRegSubtitle.text = "Rejected by Admin • Tap to re-register"
                    }
                }
            }
    }

    private fun setupClickListeners() {
        val openProfileDetails = View.OnClickListener {
            startActivity(Intent(requireContext(), EmployeeProfileActivity::class.java))
        }
        binding.cardEmployeeSummary.setOnClickListener(openProfileDetails)
        binding.menuMyProfile.setOnClickListener(openProfileDetails)

        binding.menuFaceRegistration.setOnClickListener {
            val reg = currentRegistration
            when {
                reg == null || reg.deletedAt != 0L || reg.approvalStatus == "REJECTED" -> {
                    startActivity(Intent(requireContext(), FaceRegistrationActivity::class.java))
                }
                reg.approvalStatus == "PENDING_APPROVAL" -> {
                    AppCustomDialog.show(
                        context = requireContext(),
                        title = "Under HR / Admin Review",
                        message = "Your face template is submitted and waiting for approval. You can test face matching below for demo.",
                        positiveText = "Test Match",
                        negativeText = "Close",
                        onPositiveClick = {
                            startActivity(Intent(requireContext(), FaceVerifyDemoActivity::class.java))
                        }
                    )
                }
                reg.approvalStatus == "APPROVED" -> {
                    AppCustomDialog.show(
                        context = requireContext(),
                        title = "Face Template Active",
                        message = "Your face registration is approved for attendance. You can test face matching below.",
                        positiveText = "Test Match",
                        negativeText = "OK",
                        onPositiveClick = {
                            startActivity(Intent(requireContext(), FaceVerifyDemoActivity::class.java))
                        }
                    )
                }
            }
        }

        binding.menuShiftSchedule.setOnClickListener {
            startActivity(Intent(requireContext(), ShiftScheduleActivity::class.java))
        }

        binding.menuPayslips.setOnClickListener {
            startActivity(Intent(requireContext(), PayslipListActivity::class.java))
        }

        binding.menuAnnouncementsPolicies.setOnClickListener {
            startActivity(Intent(requireContext(), AnnouncementsActivity::class.java))
        }

        binding.menuLanguage.setOnClickListener {
            val intent = Intent(requireContext(), LanguageSelectionActivity::class.java)
            intent.putExtra(LanguageSelectionActivity.EXTRA_IS_FROM_PROFILE, true)
            startActivity(intent)
        }

        binding.btnLogout.setOnClickListener {
            // Logout confirmation
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}