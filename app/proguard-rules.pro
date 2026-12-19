# 通用
-dontwarn kotlinx.**
-keepattributes *Annotation*, SourceFile, LineNumberTable

# Compose
-dontwarn androidx.compose.**
-keep class androidx.compose.** { *; }
-keepclassmembers class androidx.compose.** { *; }

# 数据层（被本地序列化/反序列化引用，防止字段被裁剪）
-keep class com.yuanbao.shiftcal.data.** { *; }
-keep class com.yuanbao.shiftcal.util.Lunar { *; }

# 桌面小组件（系统通过反射实例化）
-keep class com.yuanbao.shiftcal.widget.ScheduleWidget { *; }
-keep class com.yuanbao.shiftcal.receivers.** { *; }

# 本地备份导出的数据模型
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
