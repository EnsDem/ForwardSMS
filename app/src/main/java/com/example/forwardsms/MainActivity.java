package com.example.forwardsms;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity implements RuleAdapter.RuleActionListener {

    private DatabaseHelper db;
    private RuleAdapter ruleAdapter;
    private LogAdapter logAdapter;

    private View rootLayout;
    private MaterialCardView permissionCard;
    private TextView masterStatusText;
    private MaterialSwitch masterSwitch;
    private TabLayout tabLayout;
    private View rulesContainer;
    private View logsContainer;
    private View rulesEmptyState;
    private View logsEmptyState;
    private RecyclerView rulesRecyclerView;
    private RecyclerView logsRecyclerView;
    private ExtendedFloatingActionButton addRuleFab;

    @Nullable
    private TextInputEditText activeContactTargetInput;
    @Nullable
    private TextInputEditText activeLabelInput;
    @Nullable
    private TextInputLayout activeContactTargetLayout;

    private final Runnable forwardUpdateListener = this::refreshLogs;

    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                updatePermissionBanner();
                if (hasSmsPermissions()) {
                    Toast.makeText(this, R.string.permission_granted_toast, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, R.string.permission_denied_toast, Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> contactPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != Activity.RESULT_OK || result.getData() == null) {
                    return;
                }
                Uri contactUri = result.getData().getData();
                if (contactUri == null || activeContactTargetInput == null) {
                    return;
                }
                String[] projection = new String[]{
                        ContactsContract.CommonDataKinds.Phone.NUMBER,
                        ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
                };
                try (Cursor cursor = getContentResolver().query(contactUri, projection, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER);
                        int nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME);
                        String number = numberIdx >= 0 ? cursor.getString(numberIdx) : null;
                        String displayName = nameIdx >= 0 ? cursor.getString(nameIdx) : null;

                        if (number != null && !number.trim().isEmpty()) {
                            activeContactTargetInput.setText(number.trim());
                            if (activeContactTargetLayout != null) {
                                activeContactTargetLayout.setError(null);
                            }
                        } else {
                            Toast.makeText(this, R.string.msg_contact_pick_failed, Toast.LENGTH_SHORT).show();
                        }

                        if (activeLabelInput != null
                                && displayName != null
                                && !displayName.trim().isEmpty()
                                && (activeLabelInput.getText() == null
                                || activeLabelInput.getText().toString().trim().isEmpty())) {
                            activeLabelInput.setText(displayName.trim());
                        }
                    } else {
                        Toast.makeText(this, R.string.msg_contact_pick_failed, Toast.LENGTH_SHORT).show();
                    }
                } catch (SecurityException e) {
                    Toast.makeText(this, R.string.msg_contact_pick_failed, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = new DatabaseHelper(this);
        NotificationHelper.ensureChannel(this);

        rootLayout = findViewById(R.id.rootLayout);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        AppBarLayout appBarLayout = findViewById(R.id.appBarLayout);
        permissionCard = findViewById(R.id.permissionCard);
        MaterialButton grantPermissionBtn = findViewById(R.id.grantPermissionBtn);
        masterStatusText = findViewById(R.id.masterStatusText);
        masterSwitch = findViewById(R.id.masterSwitch);
        tabLayout = findViewById(R.id.tabLayout);
        rulesContainer = findViewById(R.id.rulesContainer);
        logsContainer = findViewById(R.id.logsContainer);
        rulesEmptyState = findViewById(R.id.rulesEmptyState);
        logsEmptyState = findViewById(R.id.logsEmptyState);
        rulesRecyclerView = findViewById(R.id.rulesRecyclerView);
        logsRecyclerView = findViewById(R.id.logsRecyclerView);
        addRuleFab = findViewById(R.id.addRuleFab);

        applyWindowInsets(appBarLayout);

        ruleAdapter = new RuleAdapter(this);
        rulesRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        rulesRecyclerView.setAdapter(ruleAdapter);

        logAdapter = new LogAdapter();
        logsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        logsRecyclerView.setAdapter(logAdapter);

        masterSwitch.setChecked(AppPreferences.isForwardingEnabled(this));
        masterSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AppPreferences.setForwardingEnabled(this, isChecked);
            updateMasterStatus();
        });

        grantPermissionBtn.setOnClickListener(v -> requestNeededPermissions());
        addRuleFab.setOnClickListener(v -> showRuleDialog(null));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                boolean showingRules = tab.getPosition() == 0;
                rulesContainer.setVisibility(showingRules ? View.VISIBLE : View.GONE);
                logsContainer.setVisibility(showingRules ? View.GONE : View.VISIBLE);
                if (showingRules) {
                    addRuleFab.show();
                } else {
                    addRuleFab.hide();
                    refreshLogs();
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        refreshAll();
        if (!hasAllRuntimePermissions()) {
            requestNeededPermissions();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        ForwardUpdateNotifier.register(forwardUpdateListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updatePermissionBanner();
        refreshAll();
    }

    @Override
    protected void onStop() {
        super.onStop();
        ForwardUpdateNotifier.unregister(forwardUpdateListener);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem notifItem = menu.findItem(R.id.action_toggle_notifications);
        if (notifItem != null) {
            notifItem.setChecked(AppPreferences.areNotificationsEnabled(this));
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_test_rules) {
            showTestRuleDialog();
            return true;
        } else if (itemId == R.id.action_toggle_notifications) {
            boolean nextState = !item.isChecked();
            AppPreferences.setNotificationsEnabled(this, nextState);
            item.setChecked(nextState);
            if (nextState && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                    && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                requestNeededPermissions();
            }
            return true;
        } else if (itemId == R.id.action_clear_logs) {
            confirmClearLogs();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onRuleToggle(ForwardRule rule, boolean enabled) {
        db.setRuleEnabled(rule.getId(), enabled);
        updateMasterStatus();
    }

    @Override
    public void onRuleEdit(ForwardRule rule) {
        showRuleDialog(rule);
    }

    @Override
    public void onRuleDelete(ForwardRule rule) {
        db.deleteRule(rule.getId());
        refreshRules();
        Snackbar.make(rootLayout, R.string.msg_rule_deleted, Snackbar.LENGTH_LONG)
                .setAnchorView(addRuleFab)
                .setAction(R.string.action_undo, v -> {
                    db.insertRule(new ForwardRule(
                            rule.getReceiveNo(),
                            rule.getForwardNo(),
                            rule.getKeyword(),
                            rule.isEnabled(),
                            rule.isIncludeSender(),
                            rule.getLabel()
                    ));
                    refreshRules();
                })
                .show();
    }

    private void applyWindowInsets(AppBarLayout appBarLayout) {
        final int fabBaseMargin = dpToPx(16);
        final int rulesBottomBase = dpToPx(96);
        final int logsBottomBase = dpToPx(24);
        final int listTopBase = dpToPx(8);

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, windowInsets) -> {
            Insets insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            appBarLayout.setPadding(insets.left, insets.top, insets.right, 0);

            rulesRecyclerView.setPadding(0, listTopBase, 0, rulesBottomBase + insets.bottom);
            logsRecyclerView.setPadding(0, listTopBase, 0, logsBottomBase + insets.bottom);

            ViewGroup.MarginLayoutParams fabParams =
                    (ViewGroup.MarginLayoutParams) addRuleFab.getLayoutParams();
            fabParams.bottomMargin = fabBaseMargin + insets.bottom;
            fabParams.rightMargin = fabBaseMargin + insets.right;
            addRuleFab.setLayoutParams(fabParams);

            return windowInsets;
        });
    }

    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    private void refreshAll() {
        refreshRules();
        refreshLogs();
    }

    private void refreshRules() {
        List<ForwardRule> rules = db.getAllRules();
        ruleAdapter.setRules(rules);
        rulesEmptyState.setVisibility(rules.isEmpty() ? View.VISIBLE : View.GONE);
        rulesRecyclerView.setVisibility(rules.isEmpty() ? View.GONE : View.VISIBLE);
        updateMasterStatus(rules);
    }

    private void refreshLogs() {
        List<ForwardLog> logs = db.getAllLogs();
        logAdapter.setLogs(logs);
        logsEmptyState.setVisibility(logs.isEmpty() ? View.VISIBLE : View.GONE);
        logsRecyclerView.setVisibility(logs.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void updateMasterStatus() {
        updateMasterStatus(db.getAllRules());
    }

    private void updateMasterStatus(List<ForwardRule> rules) {
        if (!AppPreferences.isForwardingEnabled(this)) {
            masterStatusText.setText(R.string.master_status_paused);
            return;
        }
        int activeCount = 0;
        for (ForwardRule rule : rules) {
            if (rule.isEnabled()) {
                activeCount++;
            }
        }
        if (activeCount > 0) {
            masterStatusText.setText(getString(R.string.master_status_active_count, activeCount));
        } else {
            masterStatusText.setText(R.string.master_status_active_none);
        }
    }

    private boolean hasSmsPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
                == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private boolean hasAllRuntimePermissions() {
        if (!hasSmsPermissions()) {
            return false;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private void updatePermissionBanner() {
        permissionCard.setVisibility(hasSmsPermissions() ? View.GONE : View.VISIBLE);
    }

    private void requestNeededPermissions() {
        List<String> needed = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECEIVE_SMS);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.SEND_SMS);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!needed.isEmpty()) {
            permissionLauncher.launch(needed.toArray(new String[0]));
        }
    }

    private void showRuleDialog(@Nullable ForwardRule existingRule) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_rule, null);

        TextInputEditText inputLabel = dialogView.findViewById(R.id.inputLabel);
        MaterialCheckBox checkboxAllSenders = dialogView.findViewById(R.id.checkboxAllSenders);
        TextInputLayout layoutReceiveNo = dialogView.findViewById(R.id.layoutReceiveNo);
        TextInputEditText inputReceiveNo = dialogView.findViewById(R.id.inputReceiveNo);
        TextInputLayout layoutForwardNo = dialogView.findViewById(R.id.layoutForwardNo);
        TextInputEditText inputForwardNo = dialogView.findViewById(R.id.inputForwardNo);
        TextInputEditText inputKeyword = dialogView.findViewById(R.id.inputKeyword);
        MaterialSwitch switchIncludeSender = dialogView.findViewById(R.id.switchIncludeSender);

        final String[] lastCustomSender = new String[]{""};

        if (existingRule != null) {
            inputLabel.setText(existingRule.getLabel());
            if (existingRule.isWildcard()) {
                checkboxAllSenders.setChecked(true);
                inputReceiveNo.setText(PhoneMatcher.WILDCARD);
                inputReceiveNo.setEnabled(false);
                layoutReceiveNo.setEndIconVisible(false);
            } else {
                lastCustomSender[0] = existingRule.getReceiveNo();
                inputReceiveNo.setText(existingRule.getReceiveNo());
            }
            inputForwardNo.setText(existingRule.getForwardNo());
            inputKeyword.setText(existingRule.getKeyword());
            switchIncludeSender.setChecked(existingRule.isIncludeSender());
        }

        clearErrorOnEdit(inputReceiveNo, layoutReceiveNo);
        clearErrorOnEdit(inputForwardNo, layoutForwardNo);

        checkboxAllSenders.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layoutReceiveNo.setError(null);
            if (isChecked) {
                String current = getTrimmedText(inputReceiveNo);
                if (!PhoneMatcher.isWildcard(current)) {
                    lastCustomSender[0] = current;
                }
                inputReceiveNo.setText(PhoneMatcher.WILDCARD);
                inputReceiveNo.setEnabled(false);
                layoutReceiveNo.setEndIconVisible(false);
            } else {
                inputReceiveNo.setEnabled(true);
                layoutReceiveNo.setEndIconVisible(true);
                inputReceiveNo.setText(lastCustomSender[0]);
            }
        });

        layoutReceiveNo.setEndIconOnClickListener(v ->
                launchContactPicker(inputReceiveNo, layoutReceiveNo, inputLabel));
        layoutForwardNo.setEndIconOnClickListener(v ->
                launchContactPicker(inputForwardNo, layoutForwardNo, inputLabel));

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existingRule == null ? R.string.dialog_add_rule_title : R.string.dialog_edit_rule_title)
                .setView(dialogView)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_save, null)
                .create();

        dialog.setOnDismissListener(d -> {
            activeContactTargetInput = null;
            activeLabelInput = null;
            activeContactTargetLayout = null;
        });

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            layoutReceiveNo.setError(null);
            layoutForwardNo.setError(null);

            boolean allSenders = checkboxAllSenders.isChecked();
            String receiveNo = allSenders ? PhoneMatcher.WILDCARD : getTrimmedText(inputReceiveNo);
            String forwardNo = getTrimmedText(inputForwardNo);
            String keyword = getTrimmedText(inputKeyword);
            String label = getTrimmedText(inputLabel);
            boolean includeSender = switchIncludeSender.isChecked();

            boolean valid = true;
            if (!allSenders && receiveNo.isEmpty()) {
                layoutReceiveNo.setError(getString(R.string.error_receive_required));
                valid = false;
            }
            if (!PhoneMatcher.isValidDestinationNumber(forwardNo)) {
                layoutForwardNo.setError(getString(R.string.error_forward_required));
                valid = false;
            }
            if (valid && !allSenders && PhoneMatcher.matchesSender(receiveNo, forwardNo)) {
                layoutForwardNo.setError(getString(R.string.error_same_number));
                valid = false;
            }
            if (!valid) {
                return;
            }

            boolean enabled = existingRule == null || existingRule.isEnabled();
            long ignoreId = existingRule != null ? existingRule.getId() : -1L;
            ForwardRule candidate = new ForwardRule(
                    existingRule != null ? existingRule.getId() : 0L,
                    receiveNo,
                    forwardNo,
                    keyword,
                    enabled,
                    includeSender,
                    label
            );

            if (RuleMatcher.isDuplicateRule(db.getAllRules(), candidate, ignoreId)) {
                layoutForwardNo.setError(getString(R.string.error_duplicate_rule));
                return;
            }

            if (existingRule == null) {
                db.insertRule(candidate);
                Toast.makeText(this, R.string.msg_rule_added, Toast.LENGTH_SHORT).show();
            } else {
                db.updateRule(candidate);
                Toast.makeText(this, R.string.msg_rule_updated, Toast.LENGTH_SHORT).show();
            }

            refreshRules();
            dialog.dismiss();

            if (!hasSmsPermissions()) {
                requestNeededPermissions();
            }
        });
    }

    private void launchContactPicker(TextInputEditText targetInput,
                                     TextInputLayout targetLayout,
                                     TextInputEditText labelInput) {
        activeContactTargetInput = targetInput;
        activeContactTargetLayout = targetLayout;
        activeLabelInput = labelInput;
        Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI);
        try {
            contactPickerLauncher.launch(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.msg_contact_pick_failed, Toast.LENGTH_SHORT).show();
        }
    }

    private void showTestRuleDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_test_rule, null);
        TextInputEditText senderInput = dialogView.findViewById(R.id.testSenderInput);
        TextInputEditText messageInput = dialogView.findViewById(R.id.testMessageInput);
        TextView resultText = dialogView.findViewById(R.id.testResultText);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_test_title)
                .setView(dialogView)
                .setNegativeButton(R.string.action_close, null)
                .setPositiveButton(R.string.action_run_test, null)
                .create();

        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String sender = getTrimmedText(senderInput);
            String body = messageInput.getText() != null ? messageInput.getText().toString() : "";

            if (sender.isEmpty()) {
                senderInput.setError(getString(R.string.error_receive_required));
                return;
            }

            List<RuleMatcher.ForwardAction> matches =
                    RuleMatcher.findMatchingActions(db.getEnabledRules(), sender, body);

            StringBuilder output = new StringBuilder();
            if (!AppPreferences.isForwardingEnabled(this)) {
                output.append(getString(R.string.test_forwarding_paused_note)).append("\n\n");
            }
            if (matches.isEmpty()) {
                output.append(getString(R.string.test_no_match));
            } else {
                output.append(getString(R.string.test_match_header, matches.size())).append("\n\n");
                for (int i = 0; i < matches.size(); i++) {
                    RuleMatcher.ForwardAction action = matches.get(i);
                    output.append(getString(
                            R.string.test_match_item,
                            action.getDestination(),
                            action.getFormattedMessage()
                    ));
                    if (i < matches.size() - 1) {
                        output.append("\n\n");
                    }
                }
            }
            resultText.setText(output.toString());
        });
    }

    private void confirmClearLogs() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dialog_clear_logs_title)
                .setMessage(R.string.dialog_clear_logs_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_clear, (d, which) -> {
                    db.clearLogs();
                    refreshLogs();
                    Toast.makeText(this, R.string.msg_logs_cleared, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private static String getTrimmedText(TextInputEditText editText) {
        Editable text = editText.getText();
        return text != null ? text.toString().trim() : "";
    }

    private static void clearErrorOnEdit(TextInputEditText editText, TextInputLayout layout) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }
}
