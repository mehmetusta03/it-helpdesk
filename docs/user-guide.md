# User Guide

This guide is for employees, technicians and managers who use the IT Help Desk.
The screens are in Turkish, so the guide gives the Turkish text first and the English meaning in brackets.

**Contents:** [Sign in](#1-sign-in) · [Menu](#2-menu) · [Employees](#3-employees) · [Technicians](#4-technicians) · [Managers](#5-managers) · [Notifications](#6-notifications) · [Profile](#7-profile-and-password) · [Statuses and times](#8-statuses-and-times) · [Problems](#9-common-problems)

## 1. Sign in

![Sign-in page](images/guide/01-login.png)

1. Open the address of the application (`http://localhost:8080` on your own computer).
2. Enter **Kullanıcı Adı** (username) and **Şifre** (password) and select **Giriş Yap** (sign in).

**No account yet?** Select **Kayıt Ol** (register). The password needs at least 8 characters. Every new account is an employee; a manager can give you another role.

**Demo accounts**, only in the demo setup, all with the password `password123`:

| Username | Role |
|---|---|
| `ahmet.yilmaz` | Çalışan (employee) |
| `elif.demir`, `can.ozturk` | Teknisyen (technician) |
| `zeynep.kaya` | Yönetici (manager) |

Select **Çıkış** (sign out) when you finish. To use two accounts at the same time, open the second one in a private window or in another browser. Tabs of the same browser share one account.

## 2. Menu

| Menu item | Purpose |
|---|---|
| **Dashboard** | Start page with a summary and your requests |
| **Kanban Board** | Requests in columns by status. Employees see only their own requests. |
| **+ Yeni Talep** (new request) | Open a request |
| **Bildirimler** (notifications) | Your notifications; the red number counts the unread ones |
| **Raporlar** (reports), **Denetim Kayıtları** (audit log), **Kullanıcılar** (users) | Managers only |
| **Your name** | Your profile and your role |

On a phone, swipe the menu to the left to see all items.

![Dashboard on a phone](images/guide/11-mobile-dashboard.png)

## 3. Employees

### Open a request

![New request](images/guide/03-new-request.png)

1. Select **+ Yeni Talep**.
2. Choose **Kategori** (category): Donanım (hardware), Yazılım (software), Erişim / Yetki (access) or Ağ (network).
3. Choose **Öncelik** (priority). The time in brackets is the longest time until the solution.
4. Write in **Açıklama** (description) what happens, since when and on which device. The limit is 255 characters.
5. Select **Talep Oluştur** (create request).

### Follow a request

![Dashboard of an employee](images/guide/02-dashboard-employee.png)

Select the number of a request to open it.

![Request page](images/guide/05-request-detail.png)

The page shows the details, the comments and **İşlem Geçmişi** (history). To ask or add something, write in **Yeni yorum** (new comment) and select **Yorum Ekle** (add comment). You can delete your own comments.

### Accept or reject the solution

When the status is **Çözüldü** (resolved), the box **Durum Değiştir** (change status) appears on the request page:

- **The problem is solved:** choose **Kapatıldı** (closed) and select **Güncelle** (update). A closed request cannot be opened again.
- **The problem is still there:** choose **Yeniden Açıldı** (reopened) and select **Güncelle**.

You can reopen a request three times. After that only a manager can reopen it.

## 4. Technicians

![Dashboard of a technician](images/guide/08-dashboard-technician.png)

You see all requests, but you can work only on those assigned to you.

1. **Start:** open the request, choose **Devam Ediyor** (in progress) in **Durum Değiştir** and select **Güncelle**.
2. **Inform:** write comments to the employee. Mark **Dahili not** (internal note) if the employee must not see the text.
3. **Write the solution:** fill in **Çözüm Notu Ekle** (add resolution note) and select **Kaydet** (save).
4. **Resolve:** choose **Çözüldü** (resolved) and select **Güncelle**. This works only after step 3.

The employee then closes or reopens the request. If it is reopened, start again with step 1.

## 5. Managers

### Assign a technician and change the priority

![Request page of a manager](images/guide/13-request-manager.png)

- **Teknisyen Ata** (assign technician): choose a technician and select **Ata** (assign).
- **Önceliği Değiştir** (change priority): choose the new priority and decide about the deadline:
  - **Son tarih aynı kalsın**: the deadline stays the same.
  - **Süre şimdi yeniden başlasın**: the time starts again now, with the time of the new priority.

A manager can also do everything that technicians and employees can do with a request, for example reopen it after three times.

![Kanban board](images/guide/04-kanban.png)

### Change roles

![Users](images/guide/14-users.png)

Open **Kullanıcılar** (users), choose the new role and select **Kaydet** (save). The person gets the new role at the next sign-in. You cannot change your own role.
A technician with open requests keeps the role until these requests are given to someone else.

### Reports

![Reports](images/guide/09-reports.png)

| Section | Meaning |
|---|---|
| Aktif WIP | Requests that are being worked on |
| Ort. Cycle Time, Lead Time | Average hours; both are counted from the creation of the request |
| SLA Uyumluluk, SLA İhlali | Share of requests solved in time, and number of late requests |
| Teknisyen İş Yükü | Active requests of each technician |

**Yükseltme Kontrolü Çalıştır** (run escalation check) raises the priority by one level for late requests, and for requests at risk without a technician. It runs only when you select it.

### Audit log

![Audit log](images/guide/10-audit-log.png)

**Denetim Kayıtları** lists who did what and when, newest first. **Sistem** means that the application did it, for example when a deadline was missed.

## 6. Notifications

![Notifications](images/guide/06-notifications.png)

You get a notification when a request of yours changes its status, is assigned, gets a comment, comes close to its deadline or misses it.

- **✓** marks one as read, **Tümünü Okundu İşaretle** marks all.
- **✕** deletes one.
- **Email:** enter your address in **Bildirim e-postası**. Emails are sent only if the administrator has switched them on.

## 7. Profile and Password

![Profile](images/guide/07-profile.png)

Select your name in the menu. You can change your full name, your notification settings and your password. The username cannot be changed.
The new password needs at least 8 characters and must differ from the old one.

## 8. Statuses and Times

```
Açık ──► Devam Ediyor ──► Çözüldü ──► Kapatıldı
               ▲              │
               └─ Yeniden Açıldı
```

| Status | Meaning | Who sets it |
|---|---|---|
| Açık (open) | Created, nobody works on it yet | Automatic |
| Devam Ediyor (in progress) | A technician works on it | Assigned technician, manager |
| Çözüldü (resolved) | The technician has solved it | Assigned technician, manager |
| Kapatıldı (closed) | The solution is accepted; final | Person who opened the request, manager |
| Yeniden Açıldı (reopened) | The problem is still there | Person who opened the request (three times), manager |

| Priority | Time until the solution |
|---|---|
| Kritik (critical) | 4 hours |
| Yüksek (high) | 8 hours |
| Orta (medium) | 24 hours |
| Düşük (low) | 72 hours |

| SLA status | Meaning |
|---|---|
| Zamanında (on track) | Enough time left |
| Risk Altında (at risk) | 75% of the time has passed |
| Süresi Aşıldı (breached) | The deadline was missed |
| Karşılandı (met) | Solved in time |

## 9. Common Problems

| What you see | What to do |
|---|---|
| "Talep bu sırada değişti, sayfayı yenileyin." | Someone else changed the request. Reload the page and try again. |
| The status you need is not in the list | Only the next possible steps are shown. See the order in [section 8](#8-statuses-and-times) and check the name at the top right. |
| The box **Durum Değiştir** is missing | At this moment you cannot change the status, for example because another person has to work on the request. |
| "Bu talebi görüntüleyemezsiniz." | Employees can open only their own requests. |
| Error 429 | Too many requests or sign-in attempts. Wait a minute. |
| Forgotten password | There is no reset function. Ask your administrator. |
