#ifndef AppVersion
  #define AppVersion "1.1.0"
#endif

[Setup]
AppId={{7B3E2C4A-9D1F-4E6B-A2C8-5F0D1E3B9A67}
AppName=Exam Scheduler
AppVersion={#AppVersion}
DefaultDirName={autopf}\ExamScheduler
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
MinVersion=10.0
UninstallDisplayIcon={app}\ExamScheduler.exe
OutputDir=output
OutputBaseFilename=ExamScheduler-Setup-{#AppVersion}
Compression=lzma2/normal
SolidCompression=yes
WizardStyle=modern
DisableWelcomePage=no
SetupIconFile=assets\app.ico
WizardImageFile=assets\wizard-1x.bmp,assets\wizard-2x.bmp
WizardSmallImageFile=assets\small-1x.bmp,assets\small-2x.bmp

[Tasks]
Name: "desktopicon"; Description: "{cm:CreateDesktopIcon}"; GroupDescription: "{cm:AdditionalIcons}"; Flags: unchecked

[Files]
Source: "build\image\ExamScheduler\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "..\src\main\resources\help\user-manual.pdf"; DestDir: "{app}\docs"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\Exam Scheduler"; Filename: "{app}\ExamScheduler.exe"
Name: "{autoprograms}\Exam Scheduler User Manual"; Filename: "{app}\docs\user-manual.pdf"
Name: "{autodesktop}\Exam Scheduler"; Filename: "{app}\ExamScheduler.exe"; Tasks: desktopicon

[Run]
Filename: "{app}\ExamScheduler.exe"; Description: "{cm:LaunchProgram,Exam Scheduler}"; Flags: nowait postinstall skipifsilent

[Code]
const
  NormalPriority = $00000020;
  BelowNormalPriority = $00004000;

function GetCurrentProcess: THandle;
  external 'GetCurrentProcess@kernel32.dll stdcall';

function SetPriorityClass(Process: THandle; PriorityClass: DWORD): BOOL;
  external 'SetPriorityClass@kernel32.dll stdcall';

function InitializeSetup: Boolean;
begin
  SetPriorityClass(GetCurrentProcess, BelowNormalPriority);
  Result := True;
end;

procedure CurStepChanged(CurStep: TSetupStep);
begin
  if CurStep = ssPostInstall then
    SetPriorityClass(GetCurrentProcess, NormalPriority);
end;
