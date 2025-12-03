using UnityEngine;
using System.Runtime.InteropServices;

namespace LegacyRecord.VR
{
    /// <summary>
    /// Bridge between Unity VR and Android app
    /// Handles communication via Android intent extras and callbacks
    /// </summary>
    public class AndroidBridge : MonoBehaviour
    {
        private const string ANDROID_CLASS = "com.unity3d.player.UnityPlayer";
        
#if UNITY_ANDROID && !UNITY_EDITOR
        private AndroidJavaObject currentActivity;
        private AndroidJavaObject unityPlayer;
#endif
        
        public static AndroidBridge Instance { get; private set; }
        
        void Awake()
        {
            if (Instance == null)
            {
                Instance = this;
                DontDestroyOnLoad(gameObject);
            }
            else
            {
                Destroy(gameObject);
            }
            
#if UNITY_ANDROID && !UNITY_EDITOR
            InitializeAndroid();
#endif
        }
        
        /// <summary>
        /// Initialize Android Java objects
        /// </summary>
        private void InitializeAndroid()
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                unityPlayer = new AndroidJavaClass(ANDROID_CLASS);
                currentActivity = unityPlayer.GetStatic<AndroidJavaObject>("currentActivity");
                Debug.Log("Android bridge initialized");
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to initialize Android bridge: {e.Message}");
            }
#endif
        }
        
        /// <summary>
        /// Get string from Android intent extras
        /// </summary>
        public string GetIntentExtra(string key)
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                AndroidJavaObject intent = currentActivity.Call<AndroidJavaObject>("getIntent");
                return intent.Call<string>("getStringExtra", key);
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to get intent extra '{key}': {e.Message}");
                return null;
            }
#else
            Debug.LogWarning($"GetIntentExtra called in editor mode: {key}");
            return null;
#endif
        }
        
        /// <summary>
        /// Send result back to Android app
        /// </summary>
        public void SendResultToAndroid(string key, string value)
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                AndroidJavaObject intent = new AndroidJavaObject("android.content.Intent");
                intent.Call<AndroidJavaObject>("putExtra", key, value);
                currentActivity.Call("setResult", -1, intent); // RESULT_OK = -1
                Debug.Log($"Sent result to Android: {key} = {value}");
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to send result to Android: {e.Message}");
            }
#else
            Debug.LogWarning($"SendResultToAndroid called in editor: {key} = {value}");
#endif
        }
        
        /// <summary>
        /// Close Unity VR and return to Android app
        /// </summary>
        public void ReturnToAndroid()
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                currentActivity.Call("finish");
                Debug.Log("Returning to Android app");
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to return to Android: {e.Message}");
            }
#else
            Debug.LogWarning("ReturnToAndroid called in editor mode");
            Application.Quit();
#endif
        }
        
        /// <summary>
        /// Show Android toast message
        /// </summary>
        public void ShowToast(string message, bool longDuration = false)
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                AndroidJavaClass toastClass = new AndroidJavaClass("android.widget.Toast");
                int duration = longDuration ? 1 : 0; // LENGTH_LONG = 1, LENGTH_SHORT = 0
                
                currentActivity.Call("runOnUiThread", new AndroidJavaRunnable(() =>
                {
                    AndroidJavaObject toast = toastClass.CallStatic<AndroidJavaObject>(
                        "makeText", 
                        currentActivity, 
                        message, 
                        duration
                    );
                    toast.Call("show");
                }));
                
                Debug.Log($"Toast shown: {message}");
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to show toast: {e.Message}");
            }
#else
            Debug.Log($"[TOAST] {message}");
#endif
        }
        
        /// <summary>
        /// Request Android to fetch updated memory data
        /// </summary>
        public void RequestMemoryUpdate()
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                // Call custom method in Android MainActivity
                currentActivity.Call("refreshMemoryData");
                Debug.Log("Requested memory update from Android");
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to request memory update: {e.Message}");
            }
#endif
        }
        
        /// <summary>
        /// Vibrate device (for haptic feedback)
        /// </summary>
        public void Vibrate(long milliseconds = 50)
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                AndroidJavaClass vibratorClass = new AndroidJavaClass("android.os.Vibrator");
                AndroidJavaObject vibrator = currentActivity.Call<AndroidJavaObject>(
                    "getSystemService", 
                    "vibrator"
                );
                vibrator.Call("vibrate", milliseconds);
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to vibrate: {e.Message}");
            }
#endif
        }
        
        /// <summary>
        /// Get device info from Android
        /// </summary>
        public string GetDeviceInfo()
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                AndroidJavaClass buildClass = new AndroidJavaClass("android.os.Build");
                string manufacturer = buildClass.GetStatic<string>("MANUFACTURER");
                string model = buildClass.GetStatic<string>("MODEL");
                string version = buildClass.GetStatic<string>("RELEASE");
                
                return $"{manufacturer} {model} (Android {version})";
            }
            catch (System.Exception e)
            {
                Debug.LogError($"Failed to get device info: {e.Message}");
                return "Unknown Device";
            }
#else
            return "Unity Editor";
#endif
        }
    }
}
