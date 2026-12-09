package com.loge.bottomcrop;

import android.net.Uri;
import android.os.Parcel;
import android.os.Parcelable;

public class ImageItem implements Parcelable {
    private final Uri uri;
    private final String fileName;

    public ImageItem(Uri uri, String fileName) {
        this.uri = uri;
        this.fileName = fileName;
    }

    protected ImageItem(Parcel in) {
        uri = in.readParcelable(Uri.class.getClassLoader());
        fileName = in.readString();
    }

    public static final Creator<ImageItem> CREATOR = new Creator<ImageItem>() {
        @Override
        public ImageItem createFromParcel(Parcel in) {
            return new ImageItem(in);
        }

        @Override
        public ImageItem[] newArray(int size) {
            return new ImageItem[size];
        }
    };

    public Uri getUri() {
        return uri;
    }

    public String getFileName() {
        return fileName;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeParcelable(uri, flags);
        dest.writeString(fileName);
    }
}