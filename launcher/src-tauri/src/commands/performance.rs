//! Makes a Nocturne instance fast without the player doing anything: installs Sodium and Lithium, and picks
//! video settings that suit the computer. Done once per instance, so a mod the player removes or a setting
//! they change afterwards stays that way.

use std::collections::HashSet;
use std::path::Path;
use std::time::Duration;

use crate::commands::{launch, memory_advisor, modrinth};
use crate::error::AppResult;
use crate::paths;

/// Fabric mod id and Modrinth project.
const MODS: [(&str, &str); 2] = [("sodium", "AANobbMI"), ("lithium", "gvQqBUqZ")];
/// The Minecraft version whose options are described in [`TUNED`], and its data version.
const OPTIONS_MC: (&str, &str) = ("1.21.11", "4671");

#[derive(Debug, Clone, Copy, PartialEq, Eq)]
enum Tier {
    Low,
    Medium,
    /// Comfortable with Minecraft's own defaults.
    High,
}

/// Option, values Minecraft ships with (a different one was chosen by the player), low tier, medium tier.
const TUNED: [(&str, &[&str], &str, Option<&str>); 14] = [
    ("renderDistance", &["12", "16"], "6", Some("10")),
    ("simulationDistance", &["12"], "5", Some("8")),
    ("renderClouds", &["\"true\""], "\"false\"", Some("\"fast\"")),
    ("cloudRange", &["128", "64"], "32", Some("64")),
    ("weatherRadius", &["10"], "3", Some("5")),
    ("biomeBlendRadius", &["2"], "0", Some("1")),
    ("particles", &["0"], "1", None),
    ("entityShadows", &["true"], "false", None),
    ("entityDistanceScaling", &["1.0"], "0.75", None),
    ("ao", &["true"], "false", None),
    ("cutoutLeaves", &["true"], "false", None),
    ("vignette", &["true"], "false", None),
    ("chunkSectionFadeInTime", &["0.75"], "0.0", None),
    ("menuBackgroundBlurriness", &["5"], "0", None),
];

fn tier(vram_mb: Option<u64>, ram_mb: u64, threads: usize) -> Tier {
    // Windows reports a little less than what is fitted: 6500 MB stands for "less than 8 GB".
    if vram_mb.is_some_and(|v| v < 2000) || ram_mb < 6500 || (threads <= 4 && vram_mb.unwrap_or(0) < 4000) {
        Tier::Low
    } else if vram_mb.is_some_and(|v| v >= 6000) && ram_mb >= 15000 && threads >= 12 {
        Tier::High
    } else {
        Tier::Medium
    }
}

/// Memory of a graphics card in MB; 0 for graphics built into the processor, which borrow the computer's RAM.
#[cfg_attr(not(windows), allow(dead_code))]
fn dedicated_vram_mb(name: &str, bytes: u64) -> u64 {
    let name = name.to_lowercase().replace("(tm)", "").replace("(r)", "");
    let integrated = (name.contains("intel") && !name.contains("arc")) || name.trim().ends_with("radeon graphics");
    if integrated { 0 } else { bytes / (1024 * 1024) }
}

/// The best graphics card, as its driver describes it. None when unknown.
#[cfg(windows)]
fn vram_mb() -> Option<u64> {
    const ADAPTERS: &str = "SYSTEM\\CurrentControlSet\\Control\\Class\\{4d36e968-e325-11ce-bfc1-08002be10318}";
    let adapters = windows_registry::LOCAL_MACHINE.open(ADAPTERS).ok()?;
    let names: Vec<String> = adapters.keys().ok()?.collect();
    names
        .iter()
        .filter_map(|n| {
            let card = adapters.open(n).ok()?;
            let bytes = card.get_u64("HardwareInformation.qwMemorySize").ok()?;
            Some(dedicated_vram_mb(&card.get_string("DriverDesc").unwrap_or_default(), bytes))
        })
        .max()
}

#[cfg(not(windows))]
fn vram_mb() -> Option<u64> {
    None
}

/// options.txt with the settings of a tier, leaving alone every value the player has chosen.
fn tuned_options(body: &str, tier: Tier) -> String {
    if tier == Tier::High {
        return body.to_string();
    }
    let current = |key: &str| body.lines().find_map(|l| l.strip_prefix(key)?.strip_prefix(':'));
    let mut out = body.to_string();
    // Without a version Minecraft takes the file for a very old one and converts its values.
    if current("version").is_none() {
        out = launch::upsert_option_line(&out, "version", OPTIONS_MC.1);
    }
    for (key, stock, low, medium) in TUNED {
        let Some(value) = (if tier == Tier::Low { Some(low) } else { medium }) else { continue };
        if current(key).map_or(true, |v| stock.contains(&v)) {
            out = launch::upsert_option_line(&out, key, value);
        }
    }
    // Any other preset is applied again at every start, over these values.
    launch::upsert_option_line(&out, "graphicsPreset", "\"custom\"")
}

fn fabric_json(jar: &Path) -> Option<serde_json::Value> {
    let mut zip = zip::ZipArchive::new(std::fs::File::open(jar).ok()?).ok()?;
    let entry = zip.by_name("fabric.mod.json").ok()?;
    serde_json::from_reader(entry).ok()
}

/// Ids of the mods in an instance, those the player switched off included.
fn mod_ids(mods: &Path) -> HashSet<String> {
    std::fs::read_dir(mods)
        .into_iter()
        .flatten()
        .flatten()
        .filter_map(|e| fabric_json(&e.path())?.get("id")?.as_str().map(String::from))
        .collect()
}

/// A mod of the instance that the new one may refuse to start with. The version is not compared: better to
/// skip a performance mod than to install one that stops the game from starting.
fn conflict(new_mod: &serde_json::Value, installed: &HashSet<String>) -> Option<String> {
    let breaks = new_mod.get("breaks")?.as_object()?;
    breaks.keys().find(|id| *id != "fabric-api" && installed.contains(*id)).cloned()
}

async fn install_mods(id: &str, mc: &str) -> AppResult<()> {
    let mods = paths::instance_game_dir(id).join("mods");
    let installed = mod_ids(&mods);
    for (mod_id, project) in MODS {
        if installed.contains(mod_id) {
            continue;
        }
        for item in modrinth::install_latest(id, project, mc, "fabric").await? {
            let jar = mods.join(&item.filename);
            if let Some(other) = fabric_json(&jar).and_then(|json| conflict(&json, &installed)) {
                std::fs::remove_file(&jar).map_err(|e| format!("remove {}: {e}", item.filename))?;
                let mut index = modrinth::read_content_index(id);
                index.items.retain(|i| i.project_id != item.project_id);
                modrinth::write_content_index(id, &index)?;
                log::info!("{} not added to {id}: it may not work with {other}", item.name);
            } else {
                log::info!("{} {} added to {id}", item.name, item.version_number);
            }
        }
    }
    Ok(())
}

fn tune(id: &str) -> std::io::Result<()> {
    let threads = std::thread::available_parallelism().map_or(1, |n| n.get());
    let (vram, ram) = (vram_mb(), memory_advisor::system_memory_mb());
    let tier = tier(vram, ram, threads);
    log::info!("video settings for {id}: {tier:?} (graphics memory {vram:?} MB, RAM {ram} MB, {threads} threads)");
    let path = paths::instance_game_dir(id).join("options.txt");
    let body = match std::fs::read_to_string(&path) {
        Ok(body) => body,
        Err(e) if e.kind() == std::io::ErrorKind::NotFound => String::new(),
        Err(e) => return Err(e),
    };
    let tuned = tuned_options(&body, tier);
    if tuned != body {
        std::fs::create_dir_all(paths::instance_game_dir(id))?;
        std::fs::write(&path, tuned)?;
    }
    Ok(())
}

/// Sets up a Nocturne instance that has not been yet. Never stops the game from starting: what could not be
/// downloaded is tried again at the next launch.
pub async fn ensure_set_up(id: &str, mc: &str) {
    if mc != OPTIONS_MC.0 {
        return;
    }
    let done = |step: &str| paths::instance_dir(id).join(format!(".performance-{step}"));
    let mark = |step: &str| {
        if let Err(e) = std::fs::write(done(step), "") {
            log::warn!("performance {step} of {id}: {e}");
        }
    };
    if !done("options").exists() {
        match tune(id) {
            Ok(()) => mark("options"),
            Err(e) => log::warn!("could not choose video settings for {id}: {e}"),
        }
    }
    if !done("mods").exists() {
        match tokio::time::timeout(Duration::from_secs(20), install_mods(id, mc)).await {
            Ok(Ok(())) => mark("mods"),
            Ok(Err(e)) => log::warn!("could not add performance mods to {id}: {e}"),
            Err(_) => log::warn!("performance mods for {id}: Modrinth is too slow, next launch"),
        }
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn the_computer_decides_the_tier() {
        assert_eq!(tier(Some(0), 7900, 8), Tier::Low); // laptop, graphics in the processor
        assert_eq!(tier(Some(4096), 3900, 8), Tier::Low); // little RAM
        assert_eq!(tier(None, 7900, 4), Tier::Low);
        assert_eq!(tier(Some(6144), 7900, 4), Tier::Medium);
        assert_eq!(tier(Some(4096), 16000, 12), Tier::Medium);
        assert_eq!(tier(None, 32000, 16), Tier::Medium);
        assert_eq!(tier(Some(8144), 32000, 16), Tier::High);
    }

    #[test]
    fn graphics_inside_the_processor_have_no_memory_of_their_own() {
        let gb = 1024 * 1024 * 1024;
        assert_eq!(dedicated_vram_mb("Intel(R) UHD Graphics 620", gb), 0);
        assert_eq!(dedicated_vram_mb("AMD Radeon(TM) Graphics", 4 * gb), 0);
        assert_eq!(dedicated_vram_mb("Intel(R) Arc(TM) A750 Graphics", 8 * gb), 8192);
        assert_eq!(dedicated_vram_mb("NVIDIA GeForce GTX 1650", 4 * gb), 4096);
    }

    #[test]
    fn only_untouched_settings_change() {
        let player = "version:4671\nrenderDistance:12\nsimulationDistance:7\nao:true\ngraphicsPreset:\"fancy\"\nkey_key.jump:key.keyboard.space\n";
        let low = tuned_options(player, Tier::Low);
        for line in ["version:4671", "renderDistance:6", "simulationDistance:7", "ao:false", "particles:1", "graphicsPreset:\"custom\"", "key_key.jump:key.keyboard.space"] {
            assert!(low.lines().any(|l| l == line), "{line} missing from:\n{low}");
        }
        assert!(tuned_options(player, Tier::Medium).lines().any(|l| l == "ao:true"));
        assert_eq!(tuned_options(player, Tier::High), player);
        assert!(tuned_options("", Tier::Low).starts_with("version:4671\n"));
    }

    #[test]
    fn a_mod_that_may_clash_is_not_kept() {
        let sodium = serde_json::json!({ "id": "sodium", "breaks": { "vulkanmod": "*", "fabric-api": "<0.140.0" } });
        let ids = |l: &[&str]| l.iter().map(|s| s.to_string()).collect::<HashSet<_>>();
        assert_eq!(conflict(&sodium, &ids(&["nocturne", "fabric-api"])), None);
        assert_eq!(conflict(&sodium, &ids(&["vulkanmod"])), Some("vulkanmod".into()));
    }

    /// Run by hand: `cargo test performance -- --ignored --nocapture --test-threads=1`
    #[test]
    #[ignore = "needs the network"]
    fn a_new_instance_gets_both_mods_once() {
        let root = std::env::temp_dir().join(format!("nocturne-perf-{}", uuid::Uuid::new_v4()));
        std::env::set_var("SWIFT_DATA_DIR", &root);
        let id = "test";
        std::fs::create_dir_all(paths::instance_game_dir(id)).unwrap();
        let rt = tokio::runtime::Runtime::new().unwrap();
        rt.block_on(ensure_set_up(id, OPTIONS_MC.0));
        let mods = paths::instance_game_dir(id).join("mods");
        println!("{:?} graphics memory: {:?} MB", mod_ids(&mods), vram_mb());
        assert!(mod_ids(&mods).is_superset(&HashSet::from(["sodium".to_string(), "lithium".to_string()])));
        for jar in std::fs::read_dir(&mods).unwrap().flatten() {
            std::fs::remove_file(jar.path()).unwrap();
        }
        rt.block_on(ensure_set_up(id, OPTIONS_MC.0));
        assert!(mod_ids(&mods).is_empty(), "removed mods must not come back");
        std::env::remove_var("SWIFT_DATA_DIR");
        let _ = std::fs::remove_dir_all(root);
    }
}
