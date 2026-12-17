package com.equalora.app;

public class CategoryModel {
    String title;
    String subtitle;
    int iconRes;
    int bgColorRes;

    public CategoryModel(String title, String subtitle, int iconRes, int bgColorRes) {
        this.title = title;
        this.subtitle = subtitle;
        this.iconRes = iconRes;
        this.bgColorRes = bgColorRes;
    }
}
