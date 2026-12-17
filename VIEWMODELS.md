## MainScreenViewModel

View model używany na głównym ekranie do wyświetlania katalogów skrótowych do szybkiego wysyłania danych, oraz listy serwerów

### Definicja

```kotlin 
class MainScreenViewModel : ViewModel()
```

### Repozytoria

Repozytorium bazy danych
```kotlin
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
```

### Dane

#### Enumy używane w stanach

```kotlin
  // Stan dialogu edycji/dodania katalogu
  enum class ManagementDialogState {
    Start, // Dialog w stanie startowym
    Edit, // Dialog w edycji
    EditDirectory, // Dialog w wyborze katalogu (otwarty FilePicker)
    EditServer, // Dialog w edycji serwera (lista serwerów z wyborem)
    ConfirmDelete, // Dialog potwierdzenia usunięcia katalogu
    Closed, // Dialog zamknięty
  }

  enum class DialogType {
    Edit, // Katalog jest edytowany
    Add // Katalog jest dodawany
  }
```

#### Flow i StateFlow

Dane z repozytorium
```kotlin
  val directories: Flow<List<Directory>> = repository.allDirs
  val servers: Flow<List<Server>> = repository.allServers
```

```kotlin
  // Stany pól tekstowych używanych przy edycji katalogu
  val directoryTfState: TextFieldState = TextFieldState()
  val serverTfState: TextFieldState = TextFieldState()

  // Stan dialogu edycji/dodania katalogu
  private val _managementDialog: MutableStateFlow<ManagementDialogState> =
    MutableStateFlow(ManagementDialogState.Closed)
  val managementDialog: StateFlow<ManagementDialogState> = _managementDialog.asStateFlow()

  // Typ dialogu
  private val _dialogType: MutableStateFlow<DialogType> = MutableStateFlow(DialogType.Edit)
  val dialogType: StateFlow<DialogType> = _dialogType.asStateFlow()

  // Obecnie otwarty i edytowany katalog
  private val _dialogEntry: MutableStateFlow<Directory?> = MutableStateFlow(null)
  val dialogEntry: StateFlow<Directory?> = _dialogEntry.asStateFlow()
```

### Metody
```kotlin
  // Ustaw stan dialogu. Do przejścia między etapami edycji/dodania/usunięcia katalogu
  fun setDialogState(state: ManagementDialogState)

  // Ustawianie edytowanego katalogu - noneText jest tekstem wyświetlanym jeżeli nie wybrany został serwer w katalogu 
  fun setDialogEntry(dir: Directory, noneText: String = "None")

  // Rozpocznij dialog dodawania katalogu
  fun startAdding(noneText: String)

  // Rozpocznij dialog edytowania katalogu
  fun startEditing(directory: Directory, noneText: String) 

  // Usuń obecny katalog
  fun deleteCurrentDirectory()

  // Zaktualizuj obecny katalog. Jeżeli dialog jest w trybie edycji, zaktualizuj w bazie danych
  fun updateDirectory(directory: File? = null, serverId: Int? = null)

  // Zapisz obecny katalog. Używany w trybie dodawania
  fun saveDirectory()
  
  // Dodaj pliki z katalogu do kolejki transferu.
  fun uploadFiles(dir: Directory) 
}
```


## ManageServerViewModel

View model używany w ekranie dodawania i edycji ustawień serwera

### Definicja

Argument serverId jest id serwera, jeżeli przekazane jest null, to view model używany jest do dodawania nowego serwera

```kotlin 
class ManageServerViewModel(private val serverId: Int? = null) : ViewModel()
```

### Repozytoria

Repozytorium bazy danych
```kotlin
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
```

### Dane

#### Flow i StateFlow

Dane z repozytorium. Używane do wyświetlenia szczegółów serwera w trybie edycji.
```kotlin
val server: Flow<Server?> = if (editMode) repository.flowServerById(serverId!!) else flowOf(null)
```

```kotlin
  // Czy dialog potwierdzenia usunięcia jest widoczny
  private val _deleteConfirm: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val deleteConfirm: StateFlow<Boolean> = _deleteConfirm.asStateFlow()

  // Katalog do którego pobieramy pliki z serwera
  private val _directory: MutableStateFlow<String> = MutableStateFlow(defaultDir().path + "/Download")
  val directory: StateFlow<String> = _directory.asStateFlow()

  // Stany pól tekstowych
  val nameTfState: TextFieldState = TextFieldState("Default server")
  val ipTfState: TextFieldState = TextFieldState("localhost")
  val portTfState: TextFieldState = TextFieldState("6767")
  val passwordTfState: TextFieldState = TextFieldState("")
  val directoryTfState: TextFieldState = TextFieldState(directory.value.formatPath())

  // Czy dialog wybierania folderu jest otwarty
  private val _folderPickerOpen: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val folderPickerOpen: StateFlow<Boolean> = _folderPickerOpen.asStateFlow()

  // Czy aplikacjia zapisuje dane. W trakcie zapisywania wyświetlany jest indykator ładowania
  private val _saving: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val saving: StateFlow<Boolean> = _saving.asStateFlow()

  // Kod błędu do stringResource. Jeżeli występuje błąd wyświetlany jest dialog błędu
  private val _error: MutableStateFlow<Int?> = MutableStateFlow(null)
  val error: StateFlow<Int?> = _error.asStateFlow()

  // Czy hasło jest ukryte
  private val _passwordHidden: MutableStateFlow<Boolean> = MutableStateFlow(true)
  val passwordHidden: StateFlow<Boolean> = _passwordHidden.asStateFlow()

```

### Metody
```kotlin
  // Usuwa serwer i wywołuje navHome. delete() wywołuje coroutine, 
  // przez co akcja usuwania może nie zostać zakończona jeżeli navHome byłoby wykonywane na zewnątrz tej funkcji
  fun delete(navHome: () -> Unit)
  // Zapisz edytowany/dodawany serwer
  fun save(navBack: () -> Unit)

  // Czyszczenie pól tekstowych
  fun clearName()
  fun clearIp()
  fun clearPort()
  fun clearPassword()

  // Włącz/wyłącz ukrycie hasła
  fun swapHiddenState()

  // Otwórz ekran wyboru katalogu
  fun openFolderPicker() 

  // Zamknij ekran wyboru katalogu
  fun closeFolderPicker()

  // Ustaw ścieżkę katalogu
  fun setDirPath(dir: String)
  
  // Resetuj błąd. Wywoływane po potwierdzeniu błędu w dialogu błędu
  fun resetError()

  // Włącz dialog zapytania o usunięcie serwera
  fun askForDeletion() 

  // Anuluj usunięcie serwera
  fun cancelDeletion() 

}
```

### Fabryka
Fabryka używana do ustawienia id edytowanego serwera

```kotlin
class Factory(private val serverId: Int? = null) : ViewModelProvider.Factory 
```


## FilePickerViewModel

View model używany w ekranie wyboru plików i katalogów na telefonie
 
### Definicja

Argument target to docelowy typ wyjścia, katalog, bądź plik/i

```kotlin 
class FilePickerViewModel(val target: Target = Target.MultiFile) : ViewModel()
```

### Dane
#### Enumy używane w stanach

```kotlin
  enum class Target {
    Directory,
    File,
    MultiFile
  }
```

#### Flow i StateFlow

```kotlin
  // Katalog w którym znajduje się ekran wyboru plików
  private val _currentDirectory: MutableStateFlow<File> = MutableStateFlow(defaultDir())
  val currentDirectory: StateFlow<File> = _currentDirectory.asStateFlow()

  // Lista obecnych plików. Przechowywana jest para Plik i Bool oznaczający stan wybrania pliku
  // Stan wybrania używany jest w trybie gdzie wybierane jest wiele plików
  private val _fileList: MutableStateFlow<List<Pair<File, Boolean>>> = MutableStateFlow(listOf())
  val fileList: StateFlow<List<Pair<File, Boolean>>> = _fileList.asStateFlow()

  // Indeks wybranego pliku, używany w trybach w których wybierany jest tylko jeden plik/katalog
  private val _selectedIdx: MutableStateFlow<Int> = MutableStateFlow(0)
  val selectedIdx: StateFlow<Int> = _selectedIdx.asStateFlow()

  // Czy obecnie wybierane są pliki, czy przechodzimy między katalogami
  private val _selectingFiles: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val selectingFiles: StateFlow<Boolean> = _selectingFiles.asStateFlow()
```

### Metody
```kotlin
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
  // Funkcja służąca do zwrócenia wybranych plików w callbacku
  fun getResult(): List<File> 
```

### Fabryka
Fabryka używana do ustawienia trybu wybierania pliku

```kotlin
class Factory(private val target: Target): ViewModelProvider.Factory
```

## ServerDetailsViewModel
View model używany w ekranie listy plików serwera

### Definicja
Argument serverId jest id serwera

```kotlin 
class ServerDetailsViewModel(serverId: Int) : ViewModel()
```

### Repozytoria
Repozytorium bazy danych
```kotlin
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
```

### Dane
#### Enumy używane w stanach
```kotlin 
  enum class Filter {
    Image, Video, Audio, Document, Other
  }
  enum class Order{
    Name, NameAsc, Size, SizeAsc, DateAdded, DateAddedAsc
  }
```

#### Flow i StateFlow

Dane z repozytorium
```kotlin
  val server: Flow<Server?> = repository.flowServerById(serverId)
  val files: Flow<List<File>> = repository.flowFilesFromServer(serverId)
```

```kotlin
  // Filtry, jeżeli filtr jest w liście, oznacza to że jest on włączony
  private val _filters: MutableStateFlow<List<Filter>> =
    MutableStateFlow(listOf(Filter.Image,Filter.Video, Filter.Audio, Filter.Document, Filter.Other))
  val filters: StateFlow<List<Filter>> = _filters.asStateFlow()

  // Metoda sortowania plików
  private val _order: MutableStateFlow<Order> = MutableStateFlow(Order.Name)
  val order: StateFlow<Order> = _order.asStateFlow()

  // Czy widok jest w formie kafelków czy listy
  private val _listView: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val listView: StateFlow<Boolean> = _listView.asStateFlow()
```

### Metody
```kotlin
  // Resetuj filtry do stanu domyślnego
  fun resetFilters()
  // Włącz/wyłącz filtr
  fun toggleFilter(filter: Filter)

  // Przejdź do następnej kolejności sortowania
  fun nextOrdering()

  // Przełącza między widokiem listy i kafelków
  fun changeViewStyle()

  // Pobierz plik. Wywoływane po przyciśnięciu przycisku pobierania
  fun downloadFile(file: File)
  // Remove downloaded file. Wywoływane po przyciśnięciu przycisku pobierania, kiedy plik już jest pobrany
  fun removeDownloadedFile(file: File)
```

### Fabryka
Fabryka używana do ustawienia id edytowanego serwera

```kotlin
class Factory(private val serverId: Int) : ViewModelProvider.Factory 
```




## ServerUploadFilesViewModel

View model używany w ekranie wgrywania plików na serwer

### Definicja

Argument serverId jest id serwera

```kotlin 
class ServerUploadFilesViewModel(private val serverId: Int? = null) : ViewModel()
```

### Repozytoria

Repozytorium bazy danych
```kotlin
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
```

### Dane

#### Enumy używane w stanach

```kotlin
```

#### Flow i StateFlow

Dane z repozytorium
```kotlin
  val server: Flow<Server?> = repository.flowServerById(serverId)
  val files: Flow<List<File>> = repository.flowFilesFromServer(serverId)
```

```kotlin
  // Lista plików. Zostaje zapisana przy przyciśnięciu przycisku confirm
  private val _currentFiles: MutableStateFlow<List<File>> = MutableStateFlow(listOf())
  val currentFiles: StateFlow<List<File>> = _currentFiles.asStateFlow()

  // Czy ekran wyboru plików jest otwarty
  private val _pickerOpen: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val pickerOpen: StateFlow<Boolean> = _pickerOpen.asStateFlow()
```

### Metody
```kotlin
  // Menu wybierania plików
  fun openFilePicker()
  fun closeFilePicker()

  // Dodanie wybranych plików do listy
  fun addFiles(files: List<java.io.File>){}
  // Usunięcie pliku z listy. 
  fun deleteFile(file: File)

  // Potwierdzenie wgrania plików
  fun confirm(navBack: () -> Unit)
```


## TransferQueueViewModel

View model używany w widoku kolejki transferu plików

### Definicja

```kotlin 
class TransferQueueViewModel : ViewModel()
```

### Repozytoria

Repozytorium bazy danych
```kotlin
  private val repository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
```

### Dane
#### Flow i StateFlow

Dane z repozytorium. `servers` jest używane przy edycji i dodawaniu nowych katalogów
```kotlin
  // Pliki w kolejce. Wzbogacone o dane takie jak stopień przesłania i status
  val transferQueue: Flow<List<RichTransferQueueEntity>> = repository.transferQueue.map(::enrichTransferQueueList)
```

### Metody
```kotlin
  fun cancelTransfer(entry: RichTransferQueueEntity){}
  fun cancelAll(){}
```




## UserSettingsViewModel

View model używany w ekranie dodawania i edycji ustawień aplikacji

### Definicja

```kotlin 
class UserSettingsViewModel() : ViewModel()
```

### Repozytoria

Repozytorium ustawień aplikacji
```kotlin
  private val settingsRepository: SettingsRepository = OsmiumApplication.appInstance.settingsRepository
  private val dbRepository: DatabaseRepository = OsmiumApplication.appInstance.databaseRepository
```

### Dane
#### Flow i StateFlow

Dane z repozytorium
```kotlin
  val servers: Flow<List<Server>> = dbRepository.allServers
  val settings: StateFlow<UserSettings> = repository.settings
    .stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      UserSettings()
    )
```

```kotlin
  // Czy wyświetlane jest menu wybierania katalogu
  private val _pickingDirectory: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val pickingDirectory: StateFlow<Boolean> = _pickingDirectory.asStateFlow()

  // Czy wyświetlane jest menu wybierania serwera
  private val _pickingServer: MutableStateFlow<Boolean> = MutableStateFlow(false)
  val pickingServer: StateFlow<Boolean> = _pickingServer.asStateFlow()
```

### Metody
```kotlin
  // Wybieranie katalogu
  fun startPickingDirectory()
  fun stopPickingDirectory()

  // Wybieranie serwera
  fun startPickingServer()
  fun stopPickingServer()

  // Ustawianie wartości
  fun setDefaultServer(v: Int?)
  fun setDeviceName(v: String)
  fun setImagePreview(v: Boolean)
  fun setMediaPreview(v: Boolean)
  fun setDefaultServerPassword(v: String) 
  fun setDefaultDownloadDirectory(v: String)
```
