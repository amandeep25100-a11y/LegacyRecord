using UnityEngine;
using UnityEngine.Networking;
using System;
using System.Collections;
using System.Collections.Generic;
using Newtonsoft.Json;

namespace LegacyRecord.VR
{
    /// <summary>
    /// Manages memory data fetching and caching for VR playback
    /// </summary>
    public class MemoryManager : MonoBehaviour
    {
        [Header("Server Configuration")]
        [SerializeField] public string serverBaseUrl = "http://10.93.78.91:8000";
        
        [Header("Memory Data")]
        private List<Memory> memories = new List<Memory>();
        private Dictionary<string, Texture2D> imageCache = new Dictionary<string, Texture2D>();
        private Dictionary<string, AudioClip> audioCache = new Dictionary<string, AudioClip>();
        
        public static MemoryManager Instance { get; private set; }
        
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
        }
        
        void Start()
        {
            // Try to load memory data from Android intent
            string memoryJson = GetMemoryDataFromAndroid();
            if (!string.IsNullOrEmpty(memoryJson))
            {
                LoadMemoryFromJson(memoryJson);
            }
            else
            {
                // Fallback: Fetch all memories from server
                StartCoroutine(FetchTimeline());
            }
        }
        
        /// <summary>
        /// Get memory data passed from Android app
        /// </summary>
        private string GetMemoryDataFromAndroid()
        {
#if UNITY_ANDROID && !UNITY_EDITOR
            try
            {
                using (AndroidJavaClass unityPlayer = new AndroidJavaClass("com.unity3d.player.UnityPlayer"))
                {
                    using (AndroidJavaObject activity = unityPlayer.GetStatic<AndroidJavaObject>("currentActivity"))
                    {
                        using (AndroidJavaObject intent = activity.Call<AndroidJavaObject>("getIntent"))
                        {
                            return intent.Call<string>("getStringExtra", "memory_json");
                        }
                    }
                }
            }
            catch (Exception e)
            {
                Debug.LogError($"Failed to get Android intent data: {e.Message}");
                return null;
            }
#else
            return null;
#endif
        }
        
        /// <summary>
        /// Load single memory from JSON string
        /// </summary>
        private void LoadMemoryFromJson(string json)
        {
            try
            {
                Memory memory = JsonConvert.DeserializeObject<Memory>(json);
                memories.Add(memory);
                Debug.Log($"Loaded memory: {memory.id} ({memory.type})");
                
                // Preload media
                StartCoroutine(PreloadMemoryMedia(memory));
            }
            catch (Exception e)
            {
                Debug.LogError($"Failed to parse memory JSON: {e.Message}");
            }
        }
        
        /// <summary>
        /// Fetch all memories from server timeline endpoint
        /// </summary>
        public IEnumerator FetchTimeline()
        {
            string url = $"{serverBaseUrl}/memories/timeline";
            
            using (UnityWebRequest request = UnityWebRequest.Get(url))
            {
                yield return request.SendWebRequest();
                
                if (request.result == UnityWebRequest.Result.Success)
                {
                    try
                    {
                        TimelineResponse response = JsonConvert.DeserializeObject<TimelineResponse>(request.downloadHandler.text);
                        
                        foreach (var item in response.timeline)
                        {
                            Memory memory = new Memory
                            {
                                id = item.id,
                                type = item.metadata.ContainsKey("media_type") ? item.metadata["media_type"].ToString() : "unknown",
                                filename = item.metadata.ContainsKey("filename") ? item.metadata["filename"].ToString() : "",
                                timestamp = item.metadata.ContainsKey("timestamp") ? Convert.ToInt64(item.metadata["timestamp"]) : 0,
                                transcription = item.content,
                                latitude = item.metadata.ContainsKey("latitude") ? Convert.ToDouble(item.metadata["latitude"]) : 0,
                                longitude = item.metadata.ContainsKey("longitude") ? Convert.ToDouble(item.metadata["longitude"]) : 0
                            };
                            
                            memories.Add(memory);
                        }
                        
                        Debug.Log($"Loaded {memories.Count} memories from server");
                        
                        // Preload first few memories
                        for (int i = 0; i < Mathf.Min(3, memories.Count); i++)
                        {
                            StartCoroutine(PreloadMemoryMedia(memories[i]));
                        }
                    }
                    catch (Exception e)
                    {
                        Debug.LogError($"Failed to parse timeline: {e.Message}");
                    }
                }
                else
                {
                    Debug.LogError($"Timeline fetch failed: {request.error}");
                }
            }
        }
        
        /// <summary>
        /// Preload media files for a memory
        /// </summary>
        private IEnumerator PreloadMemoryMedia(Memory memory)
        {
            if (memory.type == "image" || memory.type == "video")
            {
                yield return StartCoroutine(LoadImage(memory.filename, memory.type));
            }
            else if (memory.type == "audio")
            {
                yield return StartCoroutine(LoadAudio(memory.filename));
            }
        }
        
        /// <summary>
        /// Load image from server and cache
        /// </summary>
        public IEnumerator LoadImage(string filename, string type)
        {
            if (imageCache.ContainsKey(filename))
            {
                Debug.Log($"Image {filename} already cached");
                yield break;
            }
            
            string url = $"{serverBaseUrl}/media/{type}/{filename}";
            
            using (UnityWebRequest request = UnityWebRequestTexture.GetTexture(url))
            {
                yield return request.SendWebRequest();
                
                if (request.result == UnityWebRequest.Result.Success)
                {
                    Texture2D texture = DownloadHandlerTexture.GetContent(request);
                    imageCache[filename] = texture;
                    Debug.Log($"Loaded image: {filename} ({texture.width}x{texture.height})");
                }
                else
                {
                    Debug.LogError($"Image load failed: {request.error}");
                }
            }
        }
        
        /// <summary>
        /// Load audio from server and cache
        /// </summary>
        public IEnumerator LoadAudio(string filename)
        {
            if (audioCache.ContainsKey(filename))
            {
                Debug.Log($"Audio {filename} already cached");
                yield break;
            }
            
            string url = $"{serverBaseUrl}/media/audio/{filename}";
            
            using (UnityWebRequest request = UnityWebRequestMultimedia.GetAudioClip(url, AudioType.WAV))
            {
                yield return request.SendWebRequest();
                
                if (request.result == UnityWebRequest.Result.Success)
                {
                    AudioClip clip = DownloadHandlerAudioClip.GetContent(request);
                    audioCache[filename] = clip;
                    Debug.Log($"Loaded audio: {filename} ({clip.length}s)");
                }
                else
                {
                    Debug.LogError($"Audio load failed: {request.error}");
                }
            }
        }
        
        /// <summary>
        /// Get cached image texture
        /// </summary>
        public Texture2D GetImage(string filename)
        {
            return imageCache.ContainsKey(filename) ? imageCache[filename] : null;
        }
        
        /// <summary>
        /// Get cached audio clip
        /// </summary>
        public AudioClip GetAudio(string filename)
        {
            return audioCache.ContainsKey(filename) ? audioCache[filename] : null;
        }
        
        /// <summary>
        /// Get all loaded memories
        /// </summary>
        public List<Memory> GetMemories()
        {
            return new List<Memory>(memories);
        }
        
        /// <summary>
        /// Get memory by ID
        /// </summary>
        public Memory GetMemory(string id)
        {
            return memories.Find(m => m.id == id);
        }
    }
    
    /// <summary>
    /// Memory data structure matching Android/Backend
    /// </summary>
    [Serializable]
    public class Memory
    {
        public string id;
        public string type;
        public string filename;
        public long timestamp;
        public string transcription;
        public double latitude;
        public double longitude;
        
        public DateTime GetDateTime()
        {
            return DateTimeOffset.FromUnixTimeMilliseconds(timestamp).DateTime;
        }
        
        public Vector3 GetGPSPosition()
        {
            // Convert GPS to Unity world coordinates (simplified)
            // In real implementation, use proper geo-to-Unity conversion
            return new Vector3((float)longitude, 0f, (float)latitude);
        }
    }
    
    /// <summary>
    /// Timeline API response structure
    /// </summary>
    [Serializable]
    public class TimelineResponse
    {
        public bool success;
        public int total;
        public List<TimelineMemory> timeline;
    }
    
    [Serializable]
    public class TimelineMemory
    {
        public string id;
        public Dictionary<string, object> metadata;
        public string content;
    }
}
