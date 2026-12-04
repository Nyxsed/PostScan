# Правила R8 приложения. Библиотеки (Room, Retrofit, OkHttp, Coil, Firebase, VK ID)
# приносят свои правила сами.

# Номера строк в стектрейсах; имена классов восстанавливаются по mapping.txt
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Gson разбирает ответы VK и вложения постов в базе через рефлексию:
# поля и конструкторы моделей нельзя удалять, а обобщённые типы должны сохраняться
-keepattributes Signature,*Annotation*
-keepclassmembers class ru.nyxsed.postscan.core.data.models.** {
    <fields>;
    <init>(...);
}
-keep,allowobfuscation class ru.nyxsed.postscan.core.data.models.**
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken

# DTO выгрузки в JSON тоже собираются Gson по рефлексии: без полей файл станет пустым
-keepclassmembers class ru.nyxsed.postscan.core.data.mapper.SavedPhotosJson$* {
    <fields>;
}
