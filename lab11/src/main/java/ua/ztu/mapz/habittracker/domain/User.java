package ua.ztu.mapz.habittracker.domain;

/** Базовий користувач з діаграми класів ЛР2. */
public abstract class User {
    protected final int id;
    protected String name;
    protected String email;
    protected String password;

    protected User(int id, String name, String email, String password) {
        if (id <= 0) throw new IllegalArgumentException("Ідентифікатор користувача має бути додатним");
        this.id = id;
        updateProfile(name, email);
        changePassword(password);
    }

    public void updateProfile(String name, String email) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Ім'я не може бути порожнім");
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Електронна пошта не може бути порожньою");
        this.name = name.trim();
        this.email = email.trim();
    }

    public void changePassword(String newPassword) {
        if (newPassword == null || newPassword.isBlank()) throw new IllegalArgumentException("Пароль не може бути порожнім");
        this.password = newPassword;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
}
