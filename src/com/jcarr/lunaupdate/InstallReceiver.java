package com.jcarr.lunaupdate;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;

public class InstallReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                context.startActivity(confirm);
            }
            MainActivity.markInstalling();
            return;
        }
        if (status == PackageInstaller.STATUS_SUCCESS) {
            MainActivity.showInstallComplete();
            return;
        }
        if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
            MainActivity.report("Install was cancelled.");
            return;
        }
        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        if (message == null || message.length() == 0) {
            message = "Install did not finish.";
        }
        MainActivity.report(message);
    }
}
