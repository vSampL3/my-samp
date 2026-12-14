package com.samp.mobile.launcher;

import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;

import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.downloader.Error;
import com.downloader.OnDownloadListener;
import com.downloader.OnProgressListener;
import com.downloader.PRDownloader;
import com.downloader.PRDownloaderConfig;
import com.downloader.Progress;
import com.samp.mobile.BuildConfig;
import com.joom.paranoid.Obfuscate;
import com.samp.mobile.launcher.data.FilesData;
import com.samp.mobile.launcher.util.Util;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
@Obfuscate
public class UpdateService extends Service {

    Messenger mMessenger;
    Messenger mActivityMessenger;
    IncomingHandler mInHandler;

    public UpdateActivity.GameStatus mGameStatus = UpdateActivity.GameStatus.Unknown;
    public UpdateActivity.UpdateStatus mUpdateStatus = UpdateActivity.UpdateStatus.Undefined;

    public boolean mDownloadingStatus = false;

    public long mUpdateGameDataSize = 0;
    public long mUpdateGameDataSizeUpdated = 0;
    public String mUpdateGameURL = "";
    public int mUpdateVersion;

    public ArrayList<String> mUpdateFiles;
    public ArrayList<String> mUpdateFilesName;
    public ArrayList<Long> mUpdateFilesSize;
    public ArrayList<String> mUpdateFilesURL;

    public int mGpuType = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        HandlerThread handlerThread = new HandlerThread("ServiceStartArguments", 10);
        handlerThread.start();
        PRDownloader.initialize(getApplicationContext(), PRDownloaderConfig.newBuilder().setDatabaseEnabled(true).setReadTimeout(30000).setConnectTimeout(30000).build());
        mInHandler = new IncomingHandler(handlerThread.getLooper());
        mMessenger = new Messenger(mInHandler);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return mMessenger.getBinder();
    }

    class IncomingHandler extends Handler {
        public IncomingHandler(Looper looper) {
            super(looper);
        }

        @Override
        public void handleMessage(Message msg) {
            mActivityMessenger = msg.replyTo;
            Message obtain = null;
            Messenger messenger = null;
            if (msg.what == 0) {
                mGpuType = msg.getData().getInt("gputype");
                if(mGpuType == 0)
                {
                    Log.e("x1y2z", "GPU not found");
                    return;
                }
                startUpdating();
            } else if (msg.what == 1) {
                startGameUpdateChecking();
            } else if(msg.what == 2) {
                updateGame();
            } else if (msg.what == 4) {
                obtain = Message.obtain(mInHandler, 4);
                obtain.getData().putString("status", mUpdateStatus.name());
                UpdateService updateService = UpdateService.this;
                obtain.replyTo = updateService.mMessenger;
                messenger = updateService.mActivityMessenger;
                try {
                    messenger.send(obtain);
                } catch (RemoteException e5) {
                    e5.printStackTrace();
                }
            } else if (msg.what == 5) {
                obtain = Message.obtain(mInHandler, 5);
                obtain.getData().putString("status", mGameStatus.name());
                obtain.replyTo = mMessenger;
                try {
                    mActivityMessenger.send(obtain);
                } catch (RemoteException e5) {
                    e5.printStackTrace();
                }

            } else if (msg.what == 7) {
                mGpuType = msg.getData().getInt("gputype");
                if(mGpuType == 0)
                {
                    Log.e("x1y2z", "GPU not found");
                    return;
                }
                startUpdating();
            }

        }
    }

    void startUpdating()
    {
        setUpdateStatus(UpdateActivity.UpdateStatus.CheckUpdate);
        String updateConfigUrl = BuildConfig.SAMP_UPDATE_CONFIG_URL;
        if (updateConfigUrl == null || updateConfigUrl.trim().isEmpty()) {
            Log.e("UpdateService", "Project update manifest URL is not configured. Refusing to download third-party game files.");
            mGameStatus = UpdateActivity.GameStatus.Unknown;
            setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
            sendGameStatus();
            return;
        }
        if (!updateConfigUrl.startsWith("https://")) {
            Log.e("UpdateService", "The project update manifest must use HTTPS.");
            mGameStatus = UpdateActivity.GameStatus.Unknown;
            setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
            sendGameStatus();
            return;
        }
        Volley.newRequestQueue(getApplicationContext()).add(new StringRequest(updateConfigUrl, new Response.Listener<String>() {
            @Override
            public void onResponse(String response) {
                // Volley callbacks run on the main thread. Process the update list in background.
                new Thread(() -> {
                    try {
                        mUpdateFiles = new ArrayList<>();
                        mUpdateFilesName = new ArrayList<>();
                        mUpdateFilesSize = new ArrayList<>();
                        mUpdateFilesURL = new ArrayList<>();
                        mUpdateGameDataSize = 0;
                        mUpdateGameDataSizeUpdated = 0;
                        Util.responseFiles = "";
                        Util.responseFilesInt = 0;

                        JSONObject jSONObject = new JSONObject(response).getJSONObject("client_config");
                        mUpdateVersion = jSONObject.getInt("version_code");
                        mUpdateGameURL = jSONObject.getString("url_launcher");
                        String filesUrl = jSONObject.getString("url_cache_files");

                        getFilesInfo(filesUrl);

                        if (!isGameUpdateExists()) {
                            mGameStatus = mUpdateFiles.isEmpty()
                                    ? UpdateActivity.GameStatus.Updated
                                    : UpdateActivity.GameStatus.UpdateRequired;
                        } else {
                            mGameStatus = UpdateActivity.GameStatus.GameUpdateRequired;
                        }
                        setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
                    } catch (Exception e) {
                        Log.e("x1y2z", "Failed to process update information", e);
                        mGameStatus = UpdateActivity.GameStatus.Unknown;
                        setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
                    }
                }, "UpdateInfoParser").start();
            }
        }, new Response.ErrorListener() {
            @Override
            public void onErrorResponse(VolleyError error) {
                Log.d("x1y2z", "error " + error.toString());
                mGameStatus = UpdateActivity.GameStatus.Unknown;
                Message obtain = Message.obtain(mInHandler, 5);
                obtain.getData().putString("status", mGameStatus.name());
                obtain.replyTo = mMessenger;
                Messenger messenger = mActivityMessenger;
                if (messenger != null) {
                    try {
                        messenger.send(obtain);
                    } catch (RemoteException e5) {
                        e5.printStackTrace();
                    }
                }

            }
        }));
    }


    private boolean isSafeManifestPath(String path) {
        if (path == null || path.trim().isEmpty()) return false;
        String normalized = path.replace('\\', '/');
        if (normalized.startsWith("/") || normalized.endsWith("/")) return false;
        String[] segments = normalized.split("/");
        for (String segment : segments) {
            if (segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) return false;
            if (segment.indexOf(':') >= 0) return false;
        }
        return true;
    }

    public void getFilesInfo(String response) throws JSONException {
        new Thread(new Runnable() {
            @Override
            public void run() {
                HttpURLConnection connection = null;
                BufferedReader reader = null;

                try {
                    URL url = new URL(response);
                    connection = (HttpURLConnection) url.openConnection();
                    connection.setConnectTimeout(15000);
                    connection.setReadTimeout(15000);
                    connection.connect();


                    InputStream stream = connection.getInputStream();

                    reader = new BufferedReader(new InputStreamReader(stream));

                    StringBuffer buffer = new StringBuffer();
                    String line = "";

                    while ((line = reader.readLine()) != null) {
                        buffer.append(line+"\n");

                    }

                    Util.responseFiles = buffer.toString();
                    Util.responseFilesInt = 1;


                } catch (MalformedURLException e) {
                    e.printStackTrace();
                    Util.responseFilesInt = 2;
                } catch (IOException e) {
                    e.printStackTrace();
                    Util.responseFilesInt = 2;
                }
            }
        }).start();
        long deadline = System.currentTimeMillis() + 30000;
        while (Util.responseFilesInt == 0 && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                Util.responseFilesInt = 2;
                break;
            }
        }

        if (Util.responseFilesInt == 0) {
            Log.e("x1y2z", "Timed out while reading update file list");
            Util.responseFilesInt = 2;
        }
        if (Util.responseFilesInt == 2) {
            throw new JSONException("Unable to download update file list");
        }

        Log.d("x1y2z", "Info: " + Util.responseFiles);
        JSONObject jsonObject = new JSONObject(Util.responseFiles);
        JSONArray jsonArray = jsonObject.getJSONArray("files");
        Log.d("x1y2z", "Length: " + jsonArray.length());
        Set<String> manifestPaths = new HashSet<>();
        for(int i = 0; i<jsonArray.length(); i++) {
            FilesData fileData = new FilesData(jsonArray.getJSONObject(i).getString("name"), jsonArray.getJSONObject(i).getLong("size"), jsonArray.getJSONObject(i).getString("path"), jsonArray.getJSONObject(i).getString("url"));
            if (!isSafeManifestPath(fileData.getPath())) {
                throw new JSONException("Unsafe update file path: " + fileData.getPath());
            }
            if (fileData.getSize() < 0 || fileData.getUrl() == null || !fileData.getUrl().startsWith("https://")) {
                throw new JSONException("Invalid file size or HTTPS URL for " + fileData.getPath());
            }
            if (!manifestPaths.add(fileData.getPath())) {
                throw new JSONException("Duplicate update file path: " + fileData.getPath());
            }
            if (!fileData.getName().equals("samp_log.txt") && !fileData.getName().equals("svlog.txt") && !fileData.getName().equals("gtasatelem.set")) {
                if (!fileData.getName().equals("GTASAMP10.b") && !fileData.getName().equals(".htaccess")) {
                    if (!fileData.getName().equals("gta_sa.set")) {
                        if (!fileData.getName().equals("settings.ini")) {
                            String str = getExternalFilesDir(null) + "/";
                            File file = new File(str + fileData.getPath());
                            if (!file.exists() || file.length() != fileData.getSize()) {
                                if(!fileData.getPath().contains("player") && !fileData.getPath().contains("playerhi") && !fileData.getPath().contains("menu") && !fileData.getPath().contains("samp")) {
                                    if ((fileData.getPath().contains(".dxt.") && mGpuType != 1))
                                        continue;
                                    else if ((fileData.getPath().contains(".etc.") && mGpuType != 2))
                                        continue;
                                    else if ((fileData.getPath().contains(".pvr.") && mGpuType != 3))
                                        continue;
                                }

                                mUpdateFiles.add(fileData.getPath());
                                mUpdateFilesURL.add(fileData.getUrl());
                                Log.d("x1y2z", "File name: " + fileData.getName());
                                mUpdateFilesName.add(fileData.getName());
                                Log.d("x1y2z", "File path: " + fileData.getPath());
                                mUpdateFilesSize.add(fileData.getSize());
                                mUpdateGameDataSize=mUpdateGameDataSize+fileData.getSize();
                                Log.d("x1y2z", "File size: " + fileData.getSize());
                            }
                            Log.d("x1y2z", "Data size: " + mUpdateGameDataSize);
                        }
                    }
                }
            }
        }
    }

    public void updateGame() {
        if (isGameUpdateExists()) {
            Log.d("UpdateService", "updateGame exists");
            //setUpdateStatus(UpdateActivity.UpdateStatus.DownloadGame);
            downloadGame();
            return;
        }
        Log.d("UpdateService", "updateGame done");
        //setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
        File file = new File(getExternalFilesDir(null) + "/download/update.apk");
        Message obtain = Message.obtain(mInHandler, 2);
        obtain.getData().putBoolean("status", true);
        obtain.getData().putString("apkPath", file.getAbsolutePath());
        obtain.replyTo = mMessenger;
        if (mActivityMessenger != null) {
            try {
                mActivityMessenger.send(obtain);
            } catch (RemoteException e5) {
                e5.printStackTrace();
            }
        }
        //setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
    }


    public void startGameUpdateChecking()
    {
        if (!mUpdateFiles.isEmpty()) {
            setUpdateStatus(UpdateActivity.UpdateStatus.DownloadGameData);
            startDataUpdating();
            return;
        }

        Log.d("UpdateService", "updateGameData()");
        Message obtain = Message.obtain(this.mInHandler, 1);
        obtain.getData().putBoolean("status", true);
        obtain.replyTo = mMessenger;
        if (mActivityMessenger != null) {
            try {
                mActivityMessenger.send(obtain);
            } catch (RemoteException e5) {
                e5.printStackTrace();
            }
        }

    }

    public void setUpdateStatus(UpdateActivity.UpdateStatus updateStatus) {
        if (updateStatus.name().length() != 0 && mUpdateStatus != updateStatus) {
            mUpdateStatus = updateStatus;
            Message obtain = Message.obtain(mInHandler, 4);
            obtain.getData().putString("status", mUpdateStatus.name());
            obtain.replyTo = mMessenger;
            Messenger messenger = mActivityMessenger;
            if (messenger != null) {
                try {
                    messenger.send(obtain);
                } catch (RemoteException e5) {
                    e5.printStackTrace();
                }
            }
        }
    }


    public void startDataUpdating()
    {
        ArrayList arrayList = new ArrayList(mUpdateFiles);
        ArrayList arrayList1 = new ArrayList(mUpdateFilesName);
        ArrayList arrayList2 = new ArrayList(mUpdateFilesSize);
        ArrayList arrayList3 = new ArrayList(mUpdateFilesURL);
        mUpdateFiles.clear();
        mUpdateFilesName.clear();
        mUpdateFilesSize.clear();
        mUpdateFilesURL.clear();
        final boolean[] downloadFailed = new boolean[]{false};
        Ref.IntRef intRef = new Ref.IntRef();
        intRef.element = 0;
        Ref.LongRef longRef1 = new Ref.LongRef();
        longRef1.element = 0;
        while(intRef.element<arrayList.size()) {
            mDownloadingStatus = true;

            File baseDirectory = getExternalFilesDir(null);
            File file = new File(baseDirectory, String.valueOf(arrayList.get(intRef.element)));
            try {
                String basePath = baseDirectory.getCanonicalPath() + File.separator;
                String targetPath = file.getCanonicalPath();
                if (!targetPath.startsWith(basePath)) {
                    Log.e("UpdateService", "Refusing update path outside game directory: " + file);
                    mDownloadingStatus = false;
                    downloadFailed[0] = true;
                    break;
                }
            } catch (IOException pathError) {
                Log.e("UpdateService", "Unable to validate update destination", pathError);
                mDownloadingStatus = false;
                downloadFailed[0] = true;
                break;
            }
            File parentDirectory = file.getParentFile();
            if (parentDirectory != null) {
                parentDirectory.mkdirs();
            }
            if (file.exists()) {
                file.delete();
            }

            Ref.LongRef longRef = new Ref.LongRef();
            longRef.element = System.currentTimeMillis();

            Log.d("x1y2z", "startDataUpdating " + mUpdateGameDataSize + " " + mUpdateGameDataSizeUpdated);

            mDownloadingStatus = true;
            PRDownloader.download(String.valueOf(arrayList3.get(intRef.element)), parentDirectory.getAbsolutePath(), file.getName()).build().setOnStartOrResumeListener(null).setOnPauseListener(null).setOnCancelListener(null).setOnProgressListener(new OnProgressListener() {
                @Override
                public void onProgress(Progress progress) {
                    mDownloadingStatus = true;
                    if(System.currentTimeMillis() - longRef.element > 100) {
                        longRef.element = System.currentTimeMillis();
                        Message obtain = Message.obtain(mInHandler, 4);
                        obtain.getData().putString("status", UpdateActivity.UpdateStatus.DownloadGameData.name());
                        obtain.getData().putBoolean("withProgress", true);
                        obtain.getData().putLong("current", longRef1.element+progress.currentBytes);
                        obtain.getData().putLong("total", mUpdateGameDataSize);
                        obtain.getData().putString("filename", (String)arrayList1.get(intRef.element));
                        obtain.getData().putLong("totalfiles", arrayList.size());
                        obtain.getData().putLong("currentfile", intRef.element);
                        if (mActivityMessenger != null) {
                            try {
                                mActivityMessenger.send(obtain);
                            } catch (RemoteException e) {
                                e.printStackTrace();
                            }
                        }
                    }

                }
            }).start(new OnDownloadListener() {
                @Override
                public void onDownloadComplete() {
                    mDownloadingStatus = false;
                    longRef1.element+=(long)arrayList2.get(intRef.element);
                    Log.d("x1y2z", "completed");
                }

                @Override
                public void onError(Error error) {
                    mDownloadingStatus = false;
                    downloadFailed[0] = true;
                    Log.e("UpdateService", "Game data download failed: " + arrayList.get(intRef.element) + " - " + error.toString());
                }
            });

            do {
                try {
                    Thread.sleep(30);
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            } while (mDownloadingStatus);


            intRef.element++;

        }

        mDownloadingStatus = false;

        Log.d("UpdateService", "updateGameData()");
        Message obtain = Message.obtain(this.mInHandler, 1);
        obtain.getData().putBoolean("status", !downloadFailed[0]);
        obtain.replyTo = mMessenger;
        if (mActivityMessenger != null) {
            try {
                mActivityMessenger.send(obtain);
            } catch (RemoteException e5) {
                e5.printStackTrace();
            }
        }
    }

    public void downloadGame()
    {
        Log.d("UpdateService", "downloadGame");
        mDownloadingStatus = true;

        File file = new File(getExternalFilesDir(null) + "/download/update.apk");
        if (file.exists()) {
            file.delete();
        }

        Ref.LongRef longRef = new Ref.LongRef();
        longRef.element = System.currentTimeMillis();

        mDownloadingStatus = true;
        PRDownloader.download(mUpdateGameURL, getExternalFilesDir(null) + "/download", "update.apk").build().setOnStartOrResumeListener(null).setOnPauseListener(null).setOnCancelListener(null).setOnProgressListener(new OnProgressListener() {
            @Override
            public void onProgress(Progress progress) {
                mDownloadingStatus = true;
                if(System.currentTimeMillis() - longRef.element > 100) {
                    longRef.element = System.currentTimeMillis();
                    Message obtain = Message.obtain(mInHandler, 4);
                    obtain.getData().putString("status", UpdateActivity.UpdateStatus.DownloadGame.name());
                    obtain.getData().putBoolean("withProgress", true);
                    obtain.getData().putLong("current", progress.currentBytes);
                    obtain.getData().putLong("total", progress.totalBytes);
                    obtain.getData().putString("filename", "update.apk");
                    obtain.getData().putLong("totalfiles", 1);
                    obtain.getData().putLong("currentfile", 1);
                    if (mActivityMessenger != null) {
                        try {
                            mActivityMessenger.send(obtain);
                        } catch (RemoteException e) {
                            e.printStackTrace();
                        }
                    }
                }

            }
        }).start(new OnDownloadListener() {
            @Override
            public void onDownloadComplete() {
                Message obtain = Message.obtain(UpdateService.this.mInHandler, 2);
                obtain.getData().putBoolean("status", true);
                obtain.getData().putString("apkPath", file.getAbsolutePath());
                obtain.replyTo = mMessenger;
                if (mActivityMessenger != null) {
                    try {
                        mActivityMessenger.send(obtain);
                    } catch (RemoteException e5) {
                        e5.printStackTrace();
                    }
                }
                setUpdateStatus(UpdateActivity.UpdateStatus.Undefined);
                mDownloadingStatus = false;
                Log.d("x1y2z", "completed");
            }

            @Override
            public void onError(Error error) {
                mDownloadingStatus = false;
                downloadGame();
                Log.d("x1y2z", "error downloadgame");
            }
        });

        do {
            try {
                Thread.sleep(30);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        } while (mDownloadingStatus);

        mDownloadingStatus = false;
    }

    public boolean isGameUpdateExists() {
        try {
            PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            int installedVersion = packageInfo.versionCode;
            Log.d("x1y2z", "isGameUpdateExists -> currentVersion " + installedVersion
                    + " | mUpdateVersion " + this.mUpdateVersion);
            return installedVersion != this.mUpdateVersion;
        } catch (PackageManager.NameNotFoundException e) {
            Log.e("x1y2z", "Unable to read installed launcher version", e);
            return false;
        }
    }

    private void sendGameStatus() {
        if (mActivityMessenger == null) return;
        Message message = Message.obtain(mInHandler, 5);
        message.getData().putString("status", mGameStatus.name());
        message.replyTo = mMessenger;
        try {
            mActivityMessenger.send(message);
        } catch (RemoteException e) {
            Log.e("x1y2z", "Unable to report game status", e);
        }
    }

    private void sendLoadingScreen(boolean unpacking, String filename, long current, long total) {
        new Thread(new Runnable() {
            public void run() {
                Message obtain = Message.obtain(UpdateService.this.mInHandler, 4);
                obtain.getData().putString("status", UpdateActivity.UpdateStatus.CheckUpdate.name());
                obtain.getData().putBoolean("withProgress", true);
                obtain.getData().putString("filename", filename);
                obtain.getData().putBoolean("unpacking", unpacking);
                obtain.getData().putLong("current", current);
                obtain.getData().putLong("total", total);
                obtain.replyTo = mMessenger;
                if (mActivityMessenger != null) {
                    try {
                        mActivityMessenger.send(obtain);
                    } catch (RemoteException e5) {
                        e5.printStackTrace();
                    }
                }
            }
        }).start();
    }


}
