package pro.sketchware.activities.base;

import android.Manifest;
import android.content.Context;
import android.content.DialogInterface.OnCancelListener;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;

import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.concurrent.Future;
import java.util.function.Consumer;

import com.google.firebase.analytics.FirebaseAnalytics;

import pro.sketchware.activities.settings.fragments.language.LanguageOverrideContextWrapper;
import pro.sketchware.core.async.BackgroundTasks;
import pro.sketchware.core.async.TaskHost;
import pro.sketchware.dialogs.ProgressDialog;
import pro.sketchware.util.SystemBarInsets;
import pro.sketchware.util.UI;
import pro.sketchware.widgets.LoadingDialog;

public abstract class BaseAppCompatActivity extends AppCompatActivity {

    public FirebaseAnalytics mAnalytics;

    protected ProgressDialog progressDialog;
    private LoadingDialog lottieDialog;
    private final ArrayList<Future<?>> taskFutures = new ArrayList<>();
    private boolean laysOutEdgeToEdge;

    public void addTask(Future<?> future) {
        if (future != null) {
            taskFutures.add(future);
        }
    }

    public void cancelTasks() {
        for (Future<?> future : taskFutures) {
            if (future != null && !future.isDone() && !future.isCancelled()) {
                future.cancel(true);
            }
        }
        taskFutures.clear();
    }

    public boolean isActivityAlive() {
        return !isFinishing() && !isDestroyed();
    }

    public void runIoTask(
            String tag,
            BackgroundTasks.ThrowingRunnable work,
            Runnable onSuccess,
            Consumer<Throwable> onError
    ) {
        BackgroundTasks.runIoIfAlive(
                TaskHost.of(this),
                tag,
                work,
                onSuccess,
                onError
        );
    }

    public void runSerialTask(
            String tag,
            BackgroundTasks.ThrowingRunnable work,
            Runnable onSuccess,
            Consumer<Throwable> onError
    ) {
        BackgroundTasks.runSerialIfAlive(
                TaskHost.of(this),
                tag,
                work,
                onSuccess,
                onError
        );
    }

    public <T> void callIoTask(
            String tag,
            BackgroundTasks.ThrowingSupplier<T> work,
            Consumer<T> onSuccess,
            Consumer<Throwable> onError
    ) {
        BackgroundTasks.callIoIfAlive(
                TaskHost.of(this),
                tag,
                work,
                onSuccess,
                onError
        );
    }

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LanguageOverrideContextWrapper.wrap(newBase));
    }

    public void showProgressDialogWithCancel(OnCancelListener cancelListener) {
        if (progressDialog != null && !progressDialog.isShowing()) {
            progressDialog.setOnCancelListener(cancelListener);
            progressDialog.show();
        }
    }

    public void setProgressMessage(String message) {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.setMessage(message);
        }
    }

    public void dismissLoadingDialog() {
        try {
            if (lottieDialog != null && lottieDialog.isShowing()) {
                lottieDialog.dismiss();
            }
        } catch (Exception e) {
            lottieDialog = null;
            lottieDialog = new LoadingDialog(this);
        }
    }

    public void dismissProgressDialog() {
        try {
            if (progressDialog != null && progressDialog.isShowing()) {
                progressDialog.dismiss();
            }
        } catch (Exception e) {
            progressDialog = null;
            progressDialog = new ProgressDialog(this);
        }
    }

    public boolean isStoragePermissionGranted() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == 0
                && ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == 0;
    }

    public void showLoadingDialog() {
        if (lottieDialog != null && !lottieDialog.isShowing() && !isFinishing()) {
            lottieDialog.show();
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        lottieDialog = new LoadingDialog(this);
        progressDialog = new ProgressDialog(this);
        mAnalytics = null;
    }

    @Override
    protected void onPostCreate(@Nullable Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        applyDefaultSystemBarInsetsIfNeeded();
    }

    @Override
    public void onDestroy() {
        cancelTasks();
        if (lottieDialog != null && lottieDialog.isShowing()) {
            lottieDialog.cancelAnimation();
        }
        super.onDestroy();
    }

    @Override
    public void onPause() {
        if (lottieDialog != null && lottieDialog.isShowing()) {
            lottieDialog.pauseAnimation();
        }
        super.onPause();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (lottieDialog != null && lottieDialog.isShowing()) {
            lottieDialog.resumeAnimation();
        }
    }

    public void handleInsets(View root) {
        UI.addWindowInsetToPadding(root, WindowInsetsCompat.Type.navigationBars(), false, false, false, true);
    }

    protected void enableEdgeToEdgeNoContrast() {
        laysOutEdgeToEdge = true;
        clearDefaultSystemBarInsetsListener();
        SystemBarStyle systemBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT);
        EdgeToEdge.enable(this, systemBarStyle);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
    }

    private void applyDefaultSystemBarInsetsIfNeeded() {
        if (laysOutEdgeToEdge || Build.VERSION.SDK_INT < 35) {
            return;
        }
        View content = findViewById(android.R.id.content);
        if (content != null) {
            SystemBarInsets.keepContentClear(this);
        }
    }

    private void clearDefaultSystemBarInsetsListener() {
        if (Build.VERSION.SDK_INT < 35) {
            return;
        }
        View content = findViewById(android.R.id.content);
        if (content != null) {
            content.setOnApplyWindowInsetsListener(null);
            content.setPadding(0, 0, 0, 0);
        }
    }
}
