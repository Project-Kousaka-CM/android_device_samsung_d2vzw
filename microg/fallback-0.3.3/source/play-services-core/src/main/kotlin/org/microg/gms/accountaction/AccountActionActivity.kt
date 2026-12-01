package org.microg.gms.accountaction

import android.accounts.Account
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.google.android.gms.R

internal const val INTENT_KEY_USER_ACTION = "userAction"
internal const val INTENT_KEY_ACCOUNT_NAME = "accountName"

/** ICS-compatible replacement for the upstream Compose account-resolution UI. */
class AccountActionActivity : Activity() {
    private val requirements = ArrayList<Requirement>()
    private lateinit var content: LinearLayout
    private lateinit var finishButton: Button
    private var accountName: String = "<?>"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            @Suppress("DEPRECATION")
            val incoming = intent.getSerializableExtra(INTENT_KEY_USER_ACTION) as? Array<Requirement>
            if (incoming != null) requirements.addAll(incoming)
        } else {
            @Suppress("DEPRECATION")
            val incoming = savedInstanceState.getSerializable(INTENT_KEY_USER_ACTION) as? Array<Requirement>
            if (incoming != null) requirements.addAll(incoming)
        }
        accountName = intent.getStringExtra(INTENT_KEY_ACCOUNT_NAME) ?: "<?>"
        buildViews()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putSerializable(INTENT_KEY_USER_ACTION, requirements.toTypedArray())
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        refreshRequirements()
    }

    private fun buildViews() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(16))
        }
        root.addView(TextView(this).apply {
            text = getString(R.string.auth_action_activity_header)
            textSize = 22f
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.auth_action_activity_explanation, accountName)
            textSize = 16f
            setPadding(0, dp(12), 0, dp(16))
        })
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        finishButton = Button(this).apply {
            text = getString(R.string.auth_action_activity_finish)
            isEnabled = false
            setOnClickListener { finish() }
        }
        root.addView(finishButton, LinearLayout.LayoutParams(-2, -2).apply { gravity = Gravity.RIGHT })
        setContentView(root)
    }

    private fun refreshRequirements() {
        content.removeAllViews()
        var complete = true
        for (requirement in requirements) {
            val satisfied = checkRequirementSatisfied(requirement)
            if (!satisfied) complete = false
            val row = TextView(this).apply {
                text = "${if (satisfied) "✓" else "›"}  ${requirementTitle(requirement)}\n${if (satisfied) "" else requirementDescription(requirement)}"
                textSize = 16f
                setPadding(dp(12), dp(12), dp(12), dp(12))
                if (!satisfied) setOnClickListener { openRequirement(requirement) }
            }
            content.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        finishButton.isEnabled = complete
    }

    private fun requirementTitle(requirement: Requirement): String = when (requirement) {
        Requirement.ENABLE_CHECKIN -> getString(R.string.auth_action_step_enable_checkin)
        Requirement.ENABLE_GCM -> getString(R.string.auth_action_step_enable_gcm)
        Requirement.ALLOW_MICROG_GCM -> getString(R.string.auth_action_step_allow_microg_gcm)
        Requirement.ENABLE_LOCKSCREEN -> getString(R.string.auth_action_step_enable_lockscreen)
    }

    private fun requirementDescription(requirement: Requirement): String = when (requirement) {
        Requirement.ENABLE_CHECKIN -> getString(R.string.auth_action_step_enable_checkin_description)
        Requirement.ENABLE_GCM -> getString(R.string.auth_action_step_enable_gcm_description)
        Requirement.ALLOW_MICROG_GCM -> getString(R.string.auth_action_step_allow_microg_gcm_description)
        Requirement.ENABLE_LOCKSCREEN -> ""
    }

    private fun openRequirement(requirement: Requirement) {
        when (requirement) {
            Requirement.ENABLE_CHECKIN -> startActivity(Intent("org.microg.gms.settings.CHECKIN_SETTINGS"))
            Requirement.ENABLE_GCM -> startActivity(Intent("org.microg.gms.settings.GCM_SETTINGS"))
            Requirement.ALLOW_MICROG_GCM -> startActivity(Intent(this, org.microg.gms.ui.AskPushPermission::class.java).apply {
                putExtra(org.microg.gms.ui.AskPushPermission.EXTRA_REQUESTED_PACKAGE, "com.google.android.gms")
                putExtra(org.microg.gms.ui.AskPushPermission.EXTRA_FORCE_ASK, true)
            })
            Requirement.ENABLE_LOCKSCREEN -> try {
                startActivity(Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS))
            } catch (_: Exception) {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    companion object {
        fun createIntent(context: Context, account: Account, action: UserSatisfyRequirements) =
            Intent(context, AccountActionActivity::class.java).apply {
                putExtra(INTENT_KEY_USER_ACTION, action.actions.toTypedArray())
                putExtra(INTENT_KEY_ACCOUNT_NAME, account.name)
            }
    }
}
