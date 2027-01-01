//! Measures how many words the engine gets wrong, the way the app uses it: sound comes in parts of 0.1 s.
//!
//! accuracy <folder with models> <language> <list.tsv> <folder with wav> <number of clips> <limit, %>
//!
//! The list is from FLEURS: column 2 is the file, column 4 the text without punctuation. Exits with 1 over the limit.
use std::{env, error::Error, fs, path::Path, process::ExitCode, sync::atomic::{AtomicUsize, Ordering}, thread};
use tinyasr::{Event, Models, Options, Session};

const RATE: u32 = 16_000;
const PART: usize = 1_600;

/// Reads 16 kHz mono, 16-bit or float.
fn sound(path: &Path) -> Result<Vec<f32>, Box<dyn Error>> {
    let bytes = fs::read(path)?;
    let short = |at: usize| u16::from_le_bytes([bytes[at], bytes[at + 1]]);
    let long = |at: usize| u32::from_le_bytes([bytes[at], bytes[at + 1], bytes[at + 2], bytes[at + 3]]);
    let (mut at, mut bits) = (12, 0);
    while at + 8 <= bytes.len() {
        let size = long(at + 4) as usize;
        let start = at + 8;
        match &bytes[at..at + 4] {
            b"fmt " if (short(start + 2), long(start + 4)) != (1, RATE) => return Err("not 16 kHz mono".into()),
            b"fmt " => bits = short(start + 14),
            b"data" => {
                let data = &bytes[start..(start + size).min(bytes.len())];
                return match bits {
                    16 => Ok(data.chunks_exact(2).map(|b| f32::from(i16::from_le_bytes([b[0], b[1]])) / 32_768.0).collect()),
                    32 => Ok(data.chunks_exact(4).map(|b| f32::from_le_bytes([b[0], b[1], b[2], b[3]])).collect()),
                    _ => Err(format!("{bits} bits in a sample").into()),
                };
            }
            _ => {}
        }
        at = start + size + size % 2;
    }
    Err("no sound in the file".into())
}

fn recognize(models: &Models, language: &str, sound: &[f32]) -> Result<String, Box<dyn Error>> {
    let mut session = Session::new(models, language, Options::default())?;
    let mut words = Vec::new();
    let mut take = |events: Vec<Event>| {
        for event in events {
            match event {
                Event::Commit(new) => words.extend(new),
                Event::Replace(all) => words = all,
                _ => {}
            }
        }
    };
    sound.chunks(PART).for_each(|part| take(session.push(part)));
    take(session.finish());
    Ok(words.iter().map(|word| word.text.as_str()).collect::<Vec<_>>().join(" "))
}

/// Case, punctuation and the letter "ё" do not count.
fn words(text: &str) -> Vec<String> {
    let text = text.to_lowercase().replace('ё', "е");
    let clean: String = text.chars().map(|c| if c.is_alphanumeric() || c == '\'' { c } else { ' ' }).collect();
    clean.split_whitespace().map(|word| word.trim_matches('\'').to_string()).filter(|word| !word.is_empty()).collect()
}

/// How many words must be added, removed or changed.
fn errors(expected: &[String], actual: &[String]) -> usize {
    let mut row: Vec<usize> = (0..=actual.len()).collect();
    for (i, word) in expected.iter().enumerate() {
        let mut corner = row[0];
        row[0] = i + 1;
        for (j, other) in actual.iter().enumerate() {
            let changed = corner + usize::from(word != other);
            corner = row[j + 1];
            row[j + 1] = changed.min(corner + 1).min(row[j] + 1);
        }
    }
    row[actual.len()]
}

fn main() -> Result<ExitCode, Box<dyn Error>> {
    let args: Vec<String> = env::args().skip(1).collect();
    let [models, language, list, folder, count, limit] = args.as_slice() else {
        return Err("expected: models, language, list, folder, number of clips, limit".into());
    };
    let (count, limit): (usize, f32) = (count.parse()?, limit.parse()?);
    let models = Models::load_file(format!("{models}/en-ru-uk.tzf"), format!("{models}/silero_vad.onnx"))?;
    let list = fs::read_to_string(list)?;
    let mut clips: Vec<(&str, &str)> = list
        .lines()
        .map(|line| line.split('\t').collect::<Vec<_>>())
        .filter(|row| row.len() > 3 && Path::new(folder).join(row[1]).exists())
        .map(|row| (row[1], row[3]))
        .collect();
    clips.sort_unstable();
    clips.truncate(count);
    if clips.len() < count {
        return Err(format!("only {} clips of {count}", clips.len()).into());
    }

    let (next, wrong, total) = (AtomicUsize::new(0), AtomicUsize::new(0), AtomicUsize::new(0));
    thread::scope(|scope| {
        for _ in 0..thread::available_parallelism().map_or(1, usize::from) {
            scope.spawn(|| {
                while let Some((file, text)) = clips.get(next.fetch_add(1, Ordering::Relaxed)) {
                    let heard = sound(&Path::new(folder).join(file)).and_then(|sound| recognize(&models, language, &sound));
                    let heard = heard.unwrap_or_else(|error| panic!("{file}: {error}"));
                    let expected = words(text);
                    wrong.fetch_add(errors(&expected, &words(&heard)), Ordering::Relaxed);
                    total.fetch_add(expected.len(), Ordering::Relaxed);
                }
            });
        }
    });
    let (wrong, total) = (wrong.into_inner(), total.into_inner());
    let rate = 100.0 * wrong as f32 / total as f32;
    println!("| {language} | {count} | {wrong} of {total} | {rate:.2}% | {limit:.2}% |");
    Ok(if rate > limit { ExitCode::FAILURE } else { ExitCode::SUCCESS })
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn counts_changed_missing_and_extra_words() {
        let count = |expected, actual| errors(&words(expected), &words(actual));
        assert_eq!(count("Ещё раз, пожалуйста.", "еще раз пожалуйста"), 0);
        assert_eq!(count("buy some milk", "buy milk now"), 2);
        assert_eq!(count("buy milk", ""), 2);
        assert_eq!(count("", "buy"), 1);
    }
}
