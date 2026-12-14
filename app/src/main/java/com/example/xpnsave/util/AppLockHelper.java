package com.example.xpnsave.util;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;

import com.example.xpnsave.R;

import java.util.concurrent.Executor;

public final class AppLockHelper {

  public interface Callback {
    void onUnlocked();

    void onFailed();
  }

  private AppLockHelper() {}

  public static boolean canUseDeviceLock(@NonNull AppCompatActivity activity) {
    int status =
        BiometricManager.from(activity)
            .canAuthenticate(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL);
    return status == BiometricManager.BIOMETRIC_SUCCESS;
  }

  public static void showUnlockPrompt(@NonNull AppCompatActivity activity, @NonNull Callback callback) {
    Executor executor = ContextCompat.getMainExecutor(activity);
    BiometricPrompt prompt =
        new BiometricPrompt(
            activity,
            executor,
            new BiometricPrompt.AuthenticationCallback() {
              @Override
              public void onAuthenticationSucceeded(
                  @NonNull BiometricPrompt.AuthenticationResult result) {
                callback.onUnlocked();
              }

              @Override
              public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED
                    || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                  callback.onFailed();
                } else {
                  callback.onFailed();
                }
              }

              @Override
              public void onAuthenticationFailed() {
                // User can retry; keep overlay visible.
              }
            });

    BiometricPrompt.PromptInfo info =
        new BiometricPrompt.PromptInfo.Builder()
            .setTitle(activity.getString(R.string.app_lock_title))
            .setSubtitle(activity.getString(R.string.app_lock_subtitle))
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG
                    | BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build();
    prompt.authenticate(info);
  }
}