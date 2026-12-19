import hmac
import hashlib
import base64

APP_ID = "com.makhzooni.app"

# يجب أن يطابق المفتاح الموجود في ActivationManager.kt
SECRET = "CHANGE_THIS_SECRET_BEFORE_RELEASE_2026"


def generate_license(device_id):
    device_id = device_id.strip()

    if not device_id:
        raise ValueError("معرف الجهاز فارغ")

    data = f"{APP_ID}|{device_id}".encode("utf-8")

    signature = hmac.new(
        SECRET.encode("utf-8"),
        data,
        hashlib.sha256
    ).digest()

    return base64.urlsafe_b64encode(
        signature
    ).decode("ascii").rstrip("=")


def main():
    print("مولّد رموز تفعيل مخزوني")
    print("-----------------------")

    device_id = input("أدخل معرّف الجهاز: ").strip()

    try:
        code = generate_license(device_id)

        print("\nرمز التفعيل:")
        print(code)

    except ValueError as error:
        print(f"خطأ: {error}")


if __name__ == "__main__":
    main()
