using UnityEngine;
using UnityEngine.Video;
using System.Collections;

namespace LegacyRecord.VR
{
    /// <summary>
    /// VR media player for 360° image and video playback
    /// </summary>
    [RequireComponent(typeof(MeshRenderer))]
    public class VRMediaPlayer : MonoBehaviour
    {
        [Header("Media Sphere")]
        [SerializeField] private MeshRenderer mediaSphere;
        [SerializeField] private VideoPlayer videoPlayer;
        
        [Header("Display Settings")]
        [SerializeField] private bool invertSphere = true; // Invert normals for inside view
        [SerializeField] private float sphereRadius = 10f;
        
        private Material sphereMaterial;
        private Memory currentMemory;
        
        void Start()
        {
            if (mediaSphere == null)
            {
                mediaSphere = GetComponent<MeshRenderer>();
            }
            
            // Create sphere material for 360° display
            sphereMaterial = new Material(Shader.Find("Unlit/Texture"));
            sphereMaterial.mainTexture = Texture2D.blackTexture;
            mediaSphere.material = sphereMaterial;
            
            // Setup video player
            if (videoPlayer == null)
            {
                videoPlayer = gameObject.AddComponent<VideoPlayer>();
            }
            videoPlayer.renderMode = VideoRenderMode.MaterialOverride;
            videoPlayer.targetMaterialRenderer = mediaSphere;
            videoPlayer.isLooping = true;
            videoPlayer.playOnAwake = false;
            
            // Invert sphere for inside viewing
            if (invertSphere)
            {
                InvertSphereMesh();
            }
        }
        
        /// <summary>
        /// Play a memory in VR
        /// </summary>
        public void PlayMemory(Memory memory)
        {
            currentMemory = memory;
            
            switch (memory.type)
            {
                case "image":
                    PlayImage(memory.filename);
                    break;
                case "video":
                    PlayVideo(memory.filename);
                    break;
                case "audio":
                    PlayAudio(memory.filename);
                    break;
                default:
                    Debug.LogWarning($"Unknown memory type: {memory.type}");
                    break;
            }
        }
        
        /// <summary>
        /// Display 360° image
        /// </summary>
        private void PlayImage(string filename)
        {
            Texture2D texture = MemoryManager.Instance.GetImage(filename);
            
            if (texture != null)
            {
                // Stop video if playing
                if (videoPlayer.isPlaying)
                {
                    videoPlayer.Stop();
                }
                
                sphereMaterial.mainTexture = texture;
                Debug.Log($"Displaying image: {filename}");
            }
            else
            {
                Debug.LogError($"Image not found in cache: {filename}");
                // Try to load it
                StartCoroutine(MemoryManager.Instance.LoadImage(filename, "images"));
            }
        }
        
        /// <summary>
        /// Play 360° video
        /// </summary>
        private void PlayVideo(string filename)
        {
            string url = $"{MemoryManager.Instance.GetComponent<MemoryManager>().serverBaseUrl}/media/videos/{filename}";
            
            videoPlayer.url = url;
            videoPlayer.Prepare();
            videoPlayer.prepareCompleted += (source) =>
            {
                videoPlayer.Play();
                Debug.Log($"Playing video: {filename}");
            };
        }
        
        /// <summary>
        /// Play spatial audio only (show ambient environment)
        /// </summary>
        private void PlayAudio(string filename)
        {
            AudioClip clip = MemoryManager.Instance.GetAudio(filename);
            
            if (clip != null)
            {
                // Create 3D audio source
                GameObject audioObj = new GameObject("SpatialAudio");
                AudioSource audioSource = audioObj.AddComponent<AudioSource>();
                audioSource.clip = clip;
                audioSource.spatialBlend = 1.0f; // Full 3D
                audioSource.minDistance = 1f;
                audioSource.maxDistance = 50f;
                audioSource.rolloffMode = AudioRolloffMode.Linear;
                
                // Position audio based on GPS if available
                if (currentMemory.latitude != 0 && currentMemory.longitude != 0)
                {
                    audioObj.transform.position = currentMemory.GetGPSPosition();
                }
                
                audioSource.Play();
                
                // Show ambient environment or transcription
                DisplayAmbientEnvironment();
                
                Debug.Log($"Playing spatial audio: {filename}");
            }
            else
            {
                Debug.LogError($"Audio not found in cache: {filename}");
                StartCoroutine(MemoryManager.Instance.LoadAudio(filename));
            }
        }
        
        /// <summary>
        /// Display ambient environment for audio-only memories
        /// </summary>
        private void DisplayAmbientEnvironment()
        {
            // Show a calming gradient or skybox
            sphereMaterial.mainTexture = GenerateGradientTexture();
        }
        
        /// <summary>
        /// Generate gradient texture for ambient background
        /// </summary>
        private Texture2D GenerateGradientTexture()
        {
            Texture2D texture = new Texture2D(512, 512);
            
            for (int y = 0; y < texture.height; y++)
            {
                float t = (float)y / texture.height;
                Color color = Color.Lerp(new Color(0.1f, 0.1f, 0.3f), new Color(0.3f, 0.1f, 0.3f), t);
                
                for (int x = 0; x < texture.width; x++)
                {
                    texture.SetPixel(x, y, color);
                }
            }
            
            texture.Apply();
            return texture;
        }
        
        /// <summary>
        /// Invert sphere mesh normals for inside viewing
        /// </summary>
        private void InvertSphereMesh()
        {
            MeshFilter meshFilter = GetComponent<MeshFilter>();
            if (meshFilter != null)
            {
                Mesh mesh = meshFilter.mesh;
                Vector3[] normals = mesh.normals;
                
                for (int i = 0; i < normals.Length; i++)
                {
                    normals[i] = -normals[i];
                }
                
                mesh.normals = normals;
                
                // Reverse triangles
                for (int m = 0; m < mesh.subMeshCount; m++)
                {
                    int[] triangles = mesh.GetTriangles(m);
                    for (int i = 0; i < triangles.Length; i += 3)
                    {
                        int temp = triangles[i + 0];
                        triangles[i + 0] = triangles[i + 1];
                        triangles[i + 1] = temp;
                    }
                    mesh.SetTriangles(triangles, m);
                }
            }
        }
        
        /// <summary>
        /// Stop playback
        /// </summary>
        public void Stop()
        {
            if (videoPlayer.isPlaying)
            {
                videoPlayer.Stop();
            }
            
            sphereMaterial.mainTexture = Texture2D.blackTexture;
        }
        
        /// <summary>
        /// Get current memory being played
        /// </summary>
        public Memory GetCurrentMemory()
        {
            return currentMemory;
        }
    }
}
