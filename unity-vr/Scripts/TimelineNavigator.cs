using UnityEngine;
using UnityEngine.XR;
using System.Collections;
using System.Collections.Generic;

namespace LegacyRecord.VR
{
    /// <summary>
    /// Timeline navigator for VR memory browsing
    /// Allows users to scrub through memories chronologically
    /// </summary>
    public class TimelineNavigator : MonoBehaviour
    {
        [Header("Timeline Settings")]
        [SerializeField] private float timelineRadius = 5f;
        [SerializeField] private float memorySpacing = 1.5f;
        [SerializeField] private float rotationSpeed = 30f;
        
        [Header("UI References")]
        [SerializeField] private GameObject memoryCardPrefab;
        [SerializeField] private Transform timelineContainer;
        
        private List<Memory> memories = new List<Memory>();
        private List<GameObject> memoryCards = new List<GameObject>();
        private int currentIndex = 0;
        private float currentRotation = 0f;
        
        void Start()
        {
            LoadMemories();
            CreateTimeline();
        }
        
        void Update()
        {
            HandleInput();
            UpdateTimelineRotation();
        }
        
        /// <summary>
        /// Load memories from MemoryManager
        /// </summary>
        private void LoadMemories()
        {
            if (MemoryManager.Instance != null)
            {
                memories = MemoryManager.Instance.GetMemories();
                // Sort by timestamp (oldest to newest)
                memories.Sort((a, b) => a.timestamp.CompareTo(b.timestamp));
                Debug.Log($"Loaded {memories.Count} memories for timeline");
            }
        }
        
        /// <summary>
        /// Create circular timeline of memory cards
        /// </summary>
        private void CreateTimeline()
        {
            if (memoryCardPrefab == null)
            {
                Debug.LogError("Memory card prefab not assigned!");
                return;
            }
            
            float angleStep = 360f / Mathf.Max(memories.Count, 1);
            
            for (int i = 0; i < memories.Count; i++)
            {
                // Calculate position on circle
                float angle = i * angleStep * Mathf.Deg2Rad;
                Vector3 position = new Vector3(
                    Mathf.Sin(angle) * timelineRadius,
                    0f,
                    Mathf.Cos(angle) * timelineRadius
                );
                
                // Instantiate memory card
                GameObject card = Instantiate(memoryCardPrefab, position, Quaternion.identity, timelineContainer);
                card.name = $"MemoryCard_{i}";
                
                // Make card face center
                card.transform.LookAt(Vector3.zero);
                
                // Setup card data (you'll need to create a MemoryCard component)
                MemoryCard cardComponent = card.GetComponent<MemoryCard>();
                if (cardComponent != null)
                {
                    cardComponent.Initialize(memories[i], i);
                }
                
                memoryCards.Add(card);
            }
        }
        
        /// <summary>
        /// Handle VR controller input for timeline navigation
        /// </summary>
        private void HandleInput()
        {
            // VR Controller input (OpenXR)
            InputDevice rightHand = InputDevices.GetDeviceAtXRNode(XRNode.RightHand);
            
            // Joystick/Touchpad for rotation
            Vector2 joystickInput;
            if (rightHand.TryGetFeatureValue(CommonUsages.primary2DAxis, out joystickInput))
            {
                if (Mathf.Abs(joystickInput.x) > 0.2f)
                {
                    RotateTimeline(joystickInput.x);
                }
            }
            
            // Trigger to select current memory
            bool triggerPressed;
            if (rightHand.TryGetFeatureValue(CommonUsages.triggerButton, out triggerPressed) && triggerPressed)
            {
                SelectCurrentMemory();
            }
            
            // Keyboard fallback for testing in editor
#if UNITY_EDITOR
            if (Input.GetKey(KeyCode.LeftArrow))
            {
                RotateTimeline(-1f);
            }
            if (Input.GetKey(KeyCode.RightArrow))
            {
                RotateTimeline(1f);
            }
            if (Input.GetKeyDown(KeyCode.Space))
            {
                SelectCurrentMemory();
            }
#endif
        }
        
        /// <summary>
        /// Rotate timeline left/right
        /// </summary>
        private void RotateTimeline(float direction)
        {
            currentRotation += direction * rotationSpeed * Time.deltaTime;
        }
        
        /// <summary>
        /// Update timeline rotation smoothly
        /// </summary>
        private void UpdateTimelineRotation()
        {
            if (timelineContainer != null)
            {
                timelineContainer.rotation = Quaternion.Euler(0f, currentRotation, 0f);
                
                // Update current index based on rotation
                float normalizedRotation = (currentRotation % 360f + 360f) % 360f;
                float angleStep = 360f / Mathf.Max(memories.Count, 1);
                currentIndex = Mathf.RoundToInt(normalizedRotation / angleStep) % memories.Count;
            }
        }
        
        /// <summary>
        /// Select and play current memory
        /// </summary>
        private void SelectCurrentMemory()
        {
            if (currentIndex >= 0 && currentIndex < memories.Count)
            {
                Memory selectedMemory = memories[currentIndex];
                
                // Find VR media player and play selected memory
                VRMediaPlayer player = FindObjectOfType<VRMediaPlayer>();
                if (player != null)
                {
                    player.PlayMemory(selectedMemory);
                    AndroidBridge.Instance?.Vibrate(100); // Haptic feedback
                    Debug.Log($"Playing memory {currentIndex}: {selectedMemory.id}");
                }
            }
        }
        
        /// <summary>
        /// Jump to specific memory by index
        /// </summary>
        public void JumpToMemory(int index)
        {
            if (index >= 0 && index < memories.Count)
            {
                float angleStep = 360f / Mathf.Max(memories.Count, 1);
                currentRotation = index * angleStep;
                currentIndex = index;
            }
        }
        
        /// <summary>
        /// Get current selected memory
        /// </summary>
        public Memory GetCurrentMemory()
        {
            if (currentIndex >= 0 && currentIndex < memories.Count)
            {
                return memories[currentIndex];
            }
            return null;
        }
    }
    
    /// <summary>
    /// Individual memory card component (attach to prefab)
    /// </summary>
    public class MemoryCard : MonoBehaviour
    {
        private Memory memory;
        private int index;
        private TextMesh titleText;
        private TextMesh dateText;
        
        void Awake()
        {
            // Find or create text components
            titleText = transform.Find("TitleText")?.GetComponent<TextMesh>();
            dateText = transform.Find("DateText")?.GetComponent<TextMesh>();
        }
        
        public void Initialize(Memory mem, int idx)
        {
            memory = mem;
            index = idx;
            
            // Update display
            if (titleText != null)
            {
                titleText.text = memory.type.ToUpper();
            }
            
            if (dateText != null)
            {
                dateText.text = memory.GetDateTime().ToString("MMM dd, yyyy");
            }
            
            // Load thumbnail if image/video
            if (memory.type == "image" || memory.type == "video")
            {
                StartCoroutine(LoadThumbnail());
            }
        }
        
        private IEnumerator LoadThumbnail()
        {
            yield return StartCoroutine(MemoryManager.Instance.LoadImage(memory.filename, memory.type));
            
            Texture2D thumbnail = MemoryManager.Instance.GetImage(memory.filename);
            if (thumbnail != null)
            {
                // Apply thumbnail to card material
                Renderer renderer = GetComponent<Renderer>();
                if (renderer != null)
                {
                    renderer.material.mainTexture = thumbnail;
                }
            }
        }
    }
}
