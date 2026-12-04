```kotlin
class FilePickerViewModel(val target: Target = Target.MultiFile) : ViewModel() {
  enum class Target(val resId: Int) {
    Directory,
    File,
    MultiFile
  }

  private val _currentDirectory: MutableStateFlow<File> = MutableStateFlow(defaultDir())
  val currentDirectory: StateFlow<File> = _currentDirectory.asStateFlow()

  private val _fileList: MutableStateFlow<List<Pair<File, Boolean>>> =
    MutableStateFlow(listOf())
  val fileList: StateFlow<List<Pair<File, Boolean>>> = _fileList.asStateFlow()

  private val _selectedIdx: MutableStateFlow<Int> = MutableStateFlow(0)
  val selectedIdx: StateFlow<Int> = _selectedIdx.asStateFlow()

  private val _selectingFiles: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val selectingFiles: StateFlow<Boolean> = _selectingFiles.asStateFlow()


  // Resetuje _currentDirectory
  fun resetDirectory()
  fun goToDirectory(directory: File)
  
  // Przechodzi do nadkatalogu
  fun moveUp()

  // Dla target Multifile, ustawia selected na danym pliku z listy
  fun setSelectionFile(idx: Int, state: Boolean)

  // Dla target Directory lub File, ustawia selected na danym pliku z listy
  fun selectFile(idx: Int)
  fun clearSelections()
  fun getResult(): List<File> 

  class Factory(private val target: Target):ViewModelProvider.Factory
}
```

```kotlin
class DirectoriesListViewModel(private val repository: OsmiumRepository) : ViewModel() {
  val directories: Flow<List<Directory>> = repository.allDirs
  val servers: Flow<List<Server>> = repository.allServers

  val directoryTfState: TextFieldState = TextFieldState()
  val serverTfState: TextFieldState = TextFieldState()

  enum class ManagementDialogState {
    Start,
    Edit,
    EditDirectory,
    EditServer,
    ConfirmDelete,
    Closed,
  }

  private val _managementDialog: MutableStateFlow<ManagementDialogState> =
    MutableStateFlow(ManagementDialogState.Closed)
  val managementDialog: StateFlow<ManagementDialogState> = _managementDialog.asStateFlow()

  private val _dialogEntry: MutableStateFlow<Directory?> = MutableStateFlow(null)
  val dialogEntry: StateFlow<Directory?> = _dialogEntry.asStateFlow()

  fun setDialogEntry(dir: Directory)
  fun setDialogState(state: ManagementDialogState)
  fun addDirectory(dir: Directory)
  fun deleteCurrentDirectory()
  fun updateDirectory(directory: File? = null, serverId: Int? = null)
  fun uploadFiles(idx: Int)

  class Factory(private val repository: OsmiumRepository):ViewModelProvider.Factory 
}
```

```kotlin
class ManageServerViewModel(
  private val repository: OsmiumRepository,
  private val serverId: Int?
) : ViewModel() {
  private val _editMode: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val editMode: StateFlow<Boolean> = _editMode.asStateFlow()

  private val _deleteConfirm: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val deleteConfirm: StateFlow<Boolean> = _deleteConfirm.asStateFlow()

  private val _startingSubtitle: MutableStateFlow<String> = MutableStateFlow("")
  val startingSubtitle: StateFlow<String> = _startingSubtitle.asStateFlow()

  private val _directory: MutableStateFlow<String> = MutableStateFlow(defaultDir().path + "/Download")
  val directory: StateFlow<String> = _directory.asStateFlow()

  val nameTfState: TextFieldState = TextFieldState("Default server")
  val ipTfState: TextFieldState = TextFieldState("localhost")
  val portTfState: TextFieldState = TextFieldState("1111")
  val passwordTfState: TextFieldState = TextFieldState("")
  val directoryTfState: TextFieldState = TextFieldState(directory.value.formatPath())

  private val _folderPickerOpen: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val folderPickerOpen: StateFlow<Boolean> = _folderPickerOpen.asStateFlow()

  // Resource ID do tekstu błędu
  private val _error: MutableStateFlow<Int?> =
    MutableStateFlow(null)
  val error: StateFlow<Int?> = _error.asStateFlow()

  private val _passwordHidden: MutableStateFlow<Boolean> = MutableStateFlow(true)
  val passwordHidden: StateFlow<Boolean> = _passwordHidden.asStateFlow()

  fun delete(navHome: () -> Unit)
  fun save(navBack: () -> Unit)
  fun clearName()
  fun clearIp()
  fun clearPort()
  fun clearPassword()
  fun swapHiddenState()
  fun openFolderPicker()
  fun closeFolderPicker()
  fun setDirPath(dir: String)
  fun resetError()
  fun askForDeletion()
  fun cancelDeletion()

  class Factory(private val repository: OsmiumRepository, private val serverId: Int? = null) :
    ViewModelProvider.Factory
}
```

```kotlin
class ServerDetailsViewModel(serverId: Int, private val repository: OsmiumRepository) : ViewModel() {
  val server: Flow<Server?> = repository.flowServerById(serverId)
  val files: Flow<List<db.File>?> = repository.filesList(serverId)

  private val _filters: MutableStateFlow<List<Pair<String, Boolean>>> = MutableStateFlow(/**/)
  val filters: StateFlow<List<Pair<String, Boolean>>> = _filters.asStateFlow()

  private val _listView: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val listView: StateFlow<Boolean> = _listView.asStateFlow()

  


  class Factory(private val repository: OsmiumRepository, private val serverId: Int) : ViewModelProvider.Factory
}
```