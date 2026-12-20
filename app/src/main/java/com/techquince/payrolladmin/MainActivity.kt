package com.techquince.payrolladmin

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.techquince.payrolladmin.activity.BaseActivity
import com.techquince.payrolladmin.databinding.ActivityMainBinding
import com.techquince.payrolladmin.utils.AdminSessionManager

class MainActivity : BaseActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: AdminSessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = AdminSessionManager(this)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.fragmentContainer) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNavigation.setupWithNavController(navController)
        applyRoleBasedNavigation()
    }

    private fun applyRoleBasedNavigation() {
        val role = sessionManager.getAdminRole()
        val menu = binding.bottomNavigation.menu


        if (role == "BRANCH_MANAGER") {
            menu.findItem(R.id.payRollAdminFragment)?.isVisible = false
        }
    }
}