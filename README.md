# PhatJellyfin

> "Because your Jellyfin deserves proper metadata too."

A Jellyfin CLI music tag importer for people who need to preserve old tags without accents and modern media servers without going nuts.

### What does this program do?
PhatJellyfin reads custom metadata from your music files and imports it into Jellyfin, while leaving the original tags untouched.

### Why?

Well, I own an old Kenwood car audio head with a Phatnoise cartridge, in fact an ultra-ata HDD (A 160Gb Samsung disc in place of the
original 10Gb HDD shipped originally), which mimics a CD loader. It's a  really cool gadget and, in my humble opinion, far better than
a Spotify subscription or a pendrive as it packages a lot of features.

The downside is that is a not internationalized device so any non-english character like accented vowels, the spanish _ñ_ 
or german umlaut is replaced by am ugly blank space. My approach was to replace any of those with the ascii approach, so
the _ñ_ became _n_ or the _ö_ became _o_, and so on. It's great for the Kenwood but a pity to see in your Jellyfin managed 
library.

That's it. The reason behind this program is: _"Because your Jellyfin deserves proper metadata too."_

## How to use it

This section walks you through using `PhatJellyfin` alongside Mp3tag, a popular tag editor for Windows. I've been using it for years, and it offers plenty of useful features.

### Installation
The executables available for download from each release are portable and do not require installation.

Simply extract the ZIP or 7z archive (depending on your operating system) to the folder of your choice. You can then add that folder to your system's PATH environment variable to run PhatJellyfin from any command-line terminal.

**Note**: It's recommended to extract the application to a folder within your user profile to avoid potential permission issues. 

### The _phatjellyfin.cfg.json_ file

First, let's take a look at the configuration file. PhatJellyfin automatically creates it in the program's directory the first time you run the application, if the file does not already exist.

As of version 2.0.x the default configuration looks like:
```json
{
  "defaultServer" : "default",
  "servers" : {
    "default" : {
      "url" : "http://localhost:8096",
      "apiKey" : ""
    }
  },
  "metadata" : {
    "ALBUMARTIST" : "JF_ALBUMARTIST",
    "TITLE" : "JF_TITLE",
    "ARTIST" : "JF_ARTIST",
    "ALBUM" : "JF_ALBUM"
  },
  "configVersion" : "2.0"
}
```

If you upgrade from version 1.x, the old version format (only one server supported) will be detected and you'll be asked to upgrade to new 2.0 version format.

Accept the configuration upgrade if you want to still use this program or feel free to delete old configuration and start over.

#### defaultServer
It's the default profile used if a specific one is not included as an argument.

#### servers section
The `servers` object contains your Jellyfin servers URL and API key. Several profiles can be stored but each operation targets a single server profile.

If Jellyfin is running on the same machine, you can usually leave the default URL unchanged. Otherwise, replace it with the address of your Jellyfin server.

To generate an API key, open Jellyfin and go to Dashboard → API Keys (or Settings → API Keys, depending on your interface). Create a key and copy it into the apiKey field.

![](.readme_res/jellyfin_api_keys.png)

**Keep your API key private**. Do not share your personal configuration file or publish it with a real API key.

#### metadata section
This object maps standard Jellyfin metadata fields to the tag names you want Phat Jellyfin to use as their source.

By default, PhatJellyfin uses the `JF_` tags shown above. You can change these names to match your own tagging conventions.

### Custom tags in Mp3tag
To add these custom tags to Mp3tag, use the `Load configuration...` option in the context menu.

![](.readme_res/mp3tag_custom_tags.png)

Import the [custom tags configuration](.readme_res/Jellyfin_custom_tags.ini) file or simply add the tag using the `Customize...` option.

Once configured, you can assign values to these custom tags in Mp3tag. 
PhatJellyfin will use those values to update the corresponding metadata fields in Jellyfin, instead of using the standard tags.

![](.readme_res/mp3tag_sample_tags.png)

For example, the screenshot above shows a track whose original title is `Sample Track 01`, while its **JF_TITLE** tag contains `Sample Track JF_TITLE tag`. 
When you apply the changes with PhatJellyfin, the title displayed in Jellyfin will be `Sample Track JF_TITLE tag`, while the original TITLE tag remains 
unchanged in the audio file.

Now imagine changing `Motorhead` to `Motörhead` in Jellyfin while keeping the original, accent-free value available for an older system 
that doesn't handle special characters properly. Pretty neat, isn't it?

### PhatJellyfin usage
PhatJellyfin is a command-line application. For version 2.x several convenience commands have been added so you can manage your configuration easily. 

Its general syntax is:

```text
phatjellyfin [options] <folders>
```

`<folders>` is one or more source folders containing your music files. You can specify multiple folders in the same command, and use `--recursive` to include their subfolders.

#### Options

| Option                          | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `-a`, `--apply`                 | Apply changes to Jellyfin without asking for confirmation.                                      |
| `-l`, `--log-level`              | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |
| `-r`, `--recursive`             | Scan source folders recursively, including their subfolders.                                    |
| `-u`, `--update-all`           | Update all files in source folders, no matter if custom tags are present or not. If not present, standard tags<sup>[1]</sup> are updated                                                                                               |
| `-h`, `--help`                  | Display the command-line help.                                                                  |

<sup>[1]</sup> Standard tags are `ALBUM`, `ALBUMARTIST`, `ARTIST` and `TITLE`

### Commands

#### info

_Alias_: `list`

_Description_: List configuration information
| Option                      | Description                                                                                     |
|-----------------------------|-------------------------------------------------------------------------------------------------|
| `-l`, `--log-level`         | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |

#### add-server

_Alias_: `add`

_Description_: Add a new server profile to configuration.
| Parameter                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `name`<sup>1</sup>| Server profile name.|

| Option                      | Description                                                                                     |
|-----------------------------|-------------------------------------------------------------------------------------------------|
| `-h`, `--help`              | Display the command-line help.                                                                  |
| `-k`, `--api-key=<apiKey>`  | Server API key.|
| `-l`, `--log-level`         | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |
| `-n`, `--name=name`<sup>1</sup>             | Server profile name. |
| `-r`, `--replace`               | Replace server data if already exists (overwrite). |
| `-u`, `--url=<url>`             | Server URL, including port. |
| `-V`, `--version`               | Print version information and exit. |

Use either parameter `name` or option `-n`(`--name`) for server profile name.

#### remove-server

_Alias_: `del`

_Description_: Remove a server profile from configuration.
| Parameter                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `name`<sup>1</sup>| Server profile name.|

| Option                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `-a`, `--apply`                 | Apply changes without asking for confirmation.                                      |
| `-h`, `--help`              | Display the command-line help.                                                                  |
| `-l`, `--log-level`         | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |
| `-n`, `--name=name`<sup>1</sup> | Server profile name. |
| `-V`, `--version`               | Print version information and exit. |

Use either parameter `name` or option `-n`(`--name`) for server profile name.

#### rename-server

_Alias_: `ren`

_Description_: Rename a server profile in configuration.
| Parameter                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `name`<sup>1</sup>| Server profile name.|

| Option                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `-a`, `--apply`                 | Apply changes without asking for confirmation.                                      |
| `-h`, `--help`              | Display the command-line help.                                                                  |
| `-l`, `--log-level`         | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |
| `-n`, `--name=name`<sup>1</sup> | Server profile name. |
| `-t`, `--to=<targetName>`       | New server profile name. |
| `-V`, `--version`               | Print version information and exit. |

Use either parameter `name` or option `-n`(`--name`) for server profile name.

#### default-server

_Alias_: `default`

_Description_: Set a profile as the default in the configuration.
| Parameter                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `name`<sup>1</sup>| Server profile name.|

| Option                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `-h`, `--help`              | Display the command-line help.                                                                  |
| `-l`, `--log-level`         | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |
| `-n`, `--name=name`<sup>1</sup> | Server profile name. |
| `-V`, `--version`               | Print version information and exit. |

Use either parameter `name` or option `-n`(`--name`) for server profile name.

#### help

_Description_: Display help information about the specified command.
| Parameter                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `[COMMAND]`| The COMMAND to display the usage help message for.|

| Option                      | Description                                                                                     |
|---------------------------------|-------------------------------------------------------------------------------------------------|
| `-h`, `--help`              | Display the command-line help.                                                                  |
| `-l`, `--log-level`         | Set the logging level: `OFF`, `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. Defaults to `INFO`. |


#### Examples

Display the available options:

```powershell
phatjellyfin --help
```

Scan a music folder and its subfolders:

```powershell
phatjellyfin --recursive "D:\Music"
```

Scan multiple folders:

```powershell
phatjellyfin --recursive "D:\Music\Artist A" "D:\Music\Artist B"
```

Apply the changes to Jellyfin without asking for confirmation:

```powershell
phatjellyfin --recursive --apply "D:\Music"
```

**Warning:** The `--apply` (or `-a`) option applies changes directly to Jellyfin without prompting for confirmation. Run PhatJellyfin without this option first if you want to review the proposed changes.

**Note:** 
When `--recursive` (or `-r`) is enabled, if one of the specified folders is a subfolder of another specified folder, only the parent folder is scanned. This prevents the same files from being scanned more than once.

For example:
```powershell
phatjellyfin --recursive "D:\Music\Some Artist" C:\Temp D:\Music
```

In this example, only `C:\Temp` and `D:\Music` will be scanned, since `D:\Music\Some Artist` is already included in the recursive scan of `D:\Music`.

Add a new server profile
```powershell
phatJellyfin add-server my-server --url=http://my-url:8080 --api-key=0123456789abcdef0123456789abcdef
```

Replace an existing server profile
```powershell
phatJellyfin add-server my-server --url=http://another-url:8080 --api-key=abcdef0123456789abcdef0123456789 --replace
```

List configuration information
```powershell
phatJellyfin info
```

Set a profile as default
```powershell
phatJellyfin default-server my-server
```

Rename a server profile
```powershell
phatJellyfin rename-server my-server --to=Super-Server
```

Remove a server profile without confirmation
```powershell
phatJellyfin remove-server Super-Server --apply
```